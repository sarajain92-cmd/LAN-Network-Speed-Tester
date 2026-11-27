package netpulse.server;

import netpulse.protocol.ProtocolConstants;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;

/**
 * Handles individual client connection on the NetPulse Server.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final SpeedTestServer server;
    private final String clientAddress;
    private volatile boolean running = true;

    // Pre-allocated reusable buffer to prevent GC pressure during high-throughput tests
    private final byte[] streamBuffer = new byte[ProtocolConstants.BUFFER_SIZE];

    public ClientHandler(Socket socket, SpeedTestServer server) {
        this.socket = socket;
        this.server = server;
        this.clientAddress = socket.getRemoteSocketAddress().toString();
    }

    @Override
    public void run() {
        server.notifyClientConnected(clientAddress);

        try {
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(ProtocolConstants.SO_TIMEOUT_MS);

            DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), ProtocolConstants.BUFFER_SIZE));
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), ProtocolConstants.BUFFER_SIZE));

            while (running && !socket.isClosed()) {
                int cmd;
                try {
                    cmd = in.readByte();
                } catch (EOFException e) {
                    break; // Client closed connection cleanly
                }

                switch (cmd) {
                    case ProtocolConstants.CMD_PING_REQ:
                        handlePing(in, out);
                        break;

                    case ProtocolConstants.CMD_UPLOAD_REQ:
                        handleUpload(in, out);
                        break;

                    case ProtocolConstants.CMD_DOWNLOAD_REQ:
                        handleDownload(in, out);
                        break;

                    case ProtocolConstants.CMD_CANCEL:
                        running = false;
                        break;

                    default:
                        // Unknown command, terminate
                        running = false;
                        break;
                }
            }
        } catch (SocketException se) {
            // Normal client disconnect or reset
        } catch (Exception e) {
            server.notifyServerError("Client handler error [" + clientAddress + "]: " + e.getMessage(), e);
        } finally {
            close();
            server.notifyClientDisconnected(clientAddress);
        }
    }

    private void handlePing(DataInputStream in, DataOutputStream out) throws IOException {
        long clientTime = in.readLong();
        out.writeByte(ProtocolConstants.CMD_PING_RESP);
        out.writeLong(clientTime);
        out.flush();
    }

    private void handleUpload(DataInputStream in, DataOutputStream out) throws IOException {
        long totalExpectedBytes = in.readLong();

        // Acknowledge ready
        out.writeByte(ProtocolConstants.CMD_UPLOAD_READY);
        out.flush();

        long bytesReceived = 0;
        long startTime = System.nanoTime();
        long lastSampleTime = startTime;
        long lastSampleBytes = 0;

        while (bytesReceived < totalExpectedBytes && running) {
            int toRead = (int) Math.min(streamBuffer.length, totalExpectedBytes - bytesReceived);
            int read = in.read(streamBuffer, 0, toRead);
            if (read == -1) break;

            bytesReceived += read;

            long now = System.nanoTime();
            long sampleDiff = now - lastSampleTime;
            if (sampleDiff >= ProtocolConstants.SAMPLE_INTERVAL_MS * 1_000_000L) {
                long bytesDelta = bytesReceived - lastSampleBytes;
                double speedMbps = (bytesDelta * 8.0) / (sampleDiff / 1_000_000_000.0) / 1_000_000.0;
                server.notifyTransferProgress(clientAddress, "Upload (Receiving)", bytesReceived, speedMbps);
                lastSampleTime = now;
                lastSampleBytes = bytesReceived;
            }
        }

        long totalDurationNs = Math.max(1, System.nanoTime() - startTime);
        long durationMs = totalDurationNs / 1_000_000L;
        double avgSpeedMbps = (bytesReceived * 8.0) / (totalDurationNs / 1_000_000_000.0) / 1_000_000.0;

        // Send final upload ACK
        out.writeByte(ProtocolConstants.CMD_UPLOAD_ACK);
        out.writeLong(bytesReceived);
        out.writeLong(durationMs);
        out.flush();

        server.notifyTransferCompleted(clientAddress, "Upload (Received)", bytesReceived, avgSpeedMbps, durationMs);
    }

    private void handleDownload(DataInputStream in, DataOutputStream out) throws IOException {
        long requestedBytes = in.readLong();

        out.writeByte(ProtocolConstants.CMD_DOWNLOAD_READY);
        out.writeLong(requestedBytes);
        out.flush();

        long bytesSent = 0;
        long startTime = System.nanoTime();
        long lastSampleTime = startTime;
        long lastSampleBytes = 0;

        while (bytesSent < requestedBytes && running) {
            int toWrite = (int) Math.min(streamBuffer.length, requestedBytes - bytesSent);
            out.write(streamBuffer, 0, toWrite);
            bytesSent += toWrite;

            long now = System.nanoTime();
            long sampleDiff = now - lastSampleTime;
            if (sampleDiff >= ProtocolConstants.SAMPLE_INTERVAL_MS * 1_000_000L) {
                long bytesDelta = bytesSent - lastSampleBytes;
                double speedMbps = (bytesDelta * 8.0) / (sampleDiff / 1_000_000_000.0) / 1_000_000.0;
                server.notifyTransferProgress(clientAddress, "Download (Sending)", bytesSent, speedMbps);
                lastSampleTime = now;
                lastSampleBytes = bytesSent;
            }
        }
        out.flush();

        // Wait for client download completion ack
        try {
            in.readByte(); // CMD_DOWNLOAD_ACK
        } catch (Exception ignored) {}

        long totalDurationNs = Math.max(1, System.nanoTime() - startTime);
        long durationMs = totalDurationNs / 1_000_000L;
        double avgSpeedMbps = (bytesSent * 8.0) / (totalDurationNs / 1_000_000_000.0) / 1_000_000.0;

        server.notifyTransferCompleted(clientAddress, "Download (Sent)", bytesSent, avgSpeedMbps, durationMs);
    }

    public void close() {
        running = false;
        try {
            if (!socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {}
    }
}
