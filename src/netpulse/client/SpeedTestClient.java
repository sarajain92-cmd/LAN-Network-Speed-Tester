package netpulse.client;

import netpulse.model.SpeedSample;
import netpulse.protocol.ProtocolConstants;
import netpulse.protocol.SpeedTestResult;
import netpulse.protocol.TestType;
import netpulse.util.SpeedTestException;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * High-performance client-side benchmark engine.
 */
public class SpeedTestClient {

    public interface SpeedTestListener {
        void onTestStarted(TestType type);
        void onPingUpdate(int seq, int total, double currentPingMs, double avgPingMs, double jitterMs);
        void onTransferProgress(TestType stage, SpeedSample sample);
        void onStageCompleted(TestType stage, SpeedTestResult stageResult);
        void onTestCompleted(SpeedTestResult finalResult);
        void onError(String message, Throwable cause);
        void onCancelled();
    }

    private final TestConfig config;
    private final List<SpeedTestListener> listeners = new CopyOnWriteArrayList<>();
    private volatile boolean cancelled = false;
    private volatile Socket currentSocket = null;
    private ExecutorService testExecutor;

    public SpeedTestClient(TestConfig config) {
        this.config = config;
    }

    public void addListener(SpeedTestListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SpeedTestListener listener) {
        listeners.remove(listener);
    }

    public void startAsync() {
        cancelled = false;
        if (testExecutor != null && !testExecutor.isShutdown()) {
            testExecutor.shutdownNow();
        }
        testExecutor = Executors.newSingleThreadExecutor();
        testExecutor.submit(this::runBenchmark);
    }

    public void cancel() {
        cancelled = true;
        if (currentSocket != null) {
            try {
                currentSocket.close();
            } catch (IOException ignored) {}
        }
        if (testExecutor != null) {
            testExecutor.shutdownNow();
        }
        for (SpeedTestListener l : listeners) {
            l.onCancelled();
        }
    }

    private void runBenchmark() {
        TestType type = config.getTestType();
        for (SpeedTestListener l : listeners) {
            l.onTestStarted(type);
        }

        try {
            switch (type) {
                case PING: {
                    SpeedTestResult res = runPingTest();
                    if (!cancelled) {
                        for (SpeedTestListener l : listeners) {
                            l.onTestCompleted(res);
                        }
                    }
                    break;
                }
                case DOWNLOAD: {
                    SpeedTestResult res = runDownloadTest();
                    if (!cancelled) {
                        for (SpeedTestListener l : listeners) {
                            l.onTestCompleted(res);
                        }
                    }
                    break;
                }
                case UPLOAD: {
                    SpeedTestResult res = runUploadTest();
                    if (!cancelled) {
                        for (SpeedTestListener l : listeners) {
                            l.onTestCompleted(res);
                        }
                    }
                    break;
                }
                case FULL: {
                    // 1. Ping
                    SpeedTestResult pingRes = runPingTest();
                    if (cancelled) return;
                    for (SpeedTestListener l : listeners) {
                        l.onStageCompleted(TestType.PING, pingRes);
                    }
                    Thread.sleep(250);

                    // 2. Download
                    SpeedTestResult downRes = runDownloadTest();
                    if (cancelled) return;
                    for (SpeedTestListener l : listeners) {
                        l.onStageCompleted(TestType.DOWNLOAD, downRes);
                    }
                    Thread.sleep(250);

                    // 3. Upload
                    SpeedTestResult upRes = runUploadTest();
                    if (cancelled) return;
                    for (SpeedTestListener l : listeners) {
                        l.onStageCompleted(TestType.UPLOAD, upRes);
                    }

                    // Combined final summary result
                    SpeedTestResult combined = new SpeedTestResult(
                            TestType.FULL,
                            System.currentTimeMillis(),
                            config.getServerHost(),
                            config.getServerPort(),
                            downRes.getTotalBytes() + upRes.getTotalBytes(),
                            pingRes.getDurationMillis() + downRes.getDurationMillis() + upRes.getDurationMillis(),
                            downRes.getAverageSpeedMbps(), // Primary reported download
                            Math.max(downRes.getPeakSpeedMbps(), upRes.getPeakSpeedMbps()),
                            Math.min(downRes.getMinSpeedMbps(), upRes.getMinSpeedMbps()),
                            pingRes.getPingMs(),
                            pingRes.getJitterMs(),
                            downRes.getSamples()
                    );

                    for (SpeedTestListener l : listeners) {
                        l.onTestCompleted(combined);
                    }
                    break;
                }
            }
        } catch (InterruptedException ie) {
            if (!cancelled) {
                for (SpeedTestListener l : listeners) {
                    l.onCancelled();
                }
            }
        } catch (Exception e) {
            if (!cancelled) {
                String errorMsg = parseErrorMessage(e);
                for (SpeedTestListener l : listeners) {
                    l.onError(errorMsg, e);
                }
            }
        }
    }

    private Socket createConnectedSocket() throws IOException {
        Socket socket = new Socket();
        currentSocket = socket;
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(ProtocolConstants.SO_TIMEOUT_MS);
        socket.connect(new InetSocketAddress(config.getServerHost(), config.getServerPort()), 5000);
        return socket;
    }

    private SpeedTestResult runPingTest() throws Exception {
        int count = config.getPingCount();
        List<Double> rtts = new ArrayList<>();
        long testStart = System.currentTimeMillis();

        try (Socket socket = createConnectedSocket();
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()))) {

            for (int i = 1; i <= count && !cancelled; i++) {
                long t0 = System.nanoTime();
                out.writeByte(ProtocolConstants.CMD_PING_REQ);
                out.writeLong(t0);
                out.flush();

                in.readByte(); // CMD_PING_RESP
                in.readLong(); // echoed t0
                long t1 = System.nanoTime();

                double rttMs = (t1 - t0) / 1_000_000.0;
                rtts.add(rttMs);

                double avgPing = rtts.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                double jitter = calculateJitter(rtts);

                for (SpeedTestListener l : listeners) {
                    l.onPingUpdate(i, count, rttMs, avgPing, jitter);
                }

                Thread.sleep(40);
            }
        }

        if (cancelled) throw new InterruptedException("Ping cancelled");

        double avgPing = rtts.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double minPing = rtts.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double maxPing = rtts.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double jitter = calculateJitter(rtts);
        long duration = System.currentTimeMillis() - testStart;

        return new SpeedTestResult(
                TestType.PING,
                testStart,
                config.getServerHost(),
                config.getServerPort(),
                (long) count * 16L,
                duration,
                0,
                0,
                0,
                avgPing,
                jitter,
                new ArrayList<>()
        );
    }

    private SpeedTestResult runDownloadTest() throws Exception {
        long requestedBytes = config.getDataSizeBytes();
        List<SpeedSample> samples = new ArrayList<>();
        byte[] buffer = new byte[ProtocolConstants.BUFFER_SIZE];

        long testStart = System.currentTimeMillis();
        long bytesRead = 0;
        double peakSpeed = 0.0;
        double minSpeed = Double.MAX_VALUE;

        try (Socket socket = createConnectedSocket();
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), ProtocolConstants.BUFFER_SIZE));
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), ProtocolConstants.BUFFER_SIZE))) {

            out.writeByte(ProtocolConstants.CMD_DOWNLOAD_REQ);
            out.writeLong(requestedBytes);
            out.flush();

            byte resp = in.readByte();
            if (resp != ProtocolConstants.CMD_DOWNLOAD_READY) {
                throw new SpeedTestException("Server rejected download request (OpCode: " + resp + ")");
            }
            long serverBytes = in.readLong();

            long startTime = System.nanoTime();
            long lastSampleTime = startTime;
            long lastSampleBytes = 0;

            while (bytesRead < serverBytes && !cancelled) {
                int toRead = (int) Math.min(buffer.length, serverBytes - bytesRead);
                int r = in.read(buffer, 0, toRead);
                if (r == -1) break;

                bytesRead += r;
                long now = System.nanoTime();
                long sampleDiff = now - lastSampleTime;

                if (sampleDiff >= ProtocolConstants.SAMPLE_INTERVAL_MS * 1_000_000L || bytesRead >= serverBytes) {
                    long bytesDelta = bytesRead - lastSampleBytes;
                    double instantSpeedMbps = (bytesDelta * 8.0) / (sampleDiff / 1_000_000_000.0) / 1_000_000.0;
                    long totalElapsedNs = Math.max(1, now - startTime);
                    double avgSpeedMbps = (bytesRead * 8.0) / (totalElapsedNs / 1_000_000_000.0) / 1_000_000.0;
                    double progress = (double) bytesRead / serverBytes;

                    peakSpeed = Math.max(peakSpeed, instantSpeedMbps);
                    if (instantSpeedMbps > 0) {
                        minSpeed = Math.min(minSpeed, instantSpeedMbps);
                    }

                    SpeedSample sample = new SpeedSample(
                            System.currentTimeMillis(),
                            bytesRead,
                            instantSpeedMbps,
                            avgSpeedMbps,
                            progress
                    );
                    samples.add(sample);

                    for (SpeedTestListener l : listeners) {
                        l.onTransferProgress(TestType.DOWNLOAD, sample);
                    }

                    lastSampleTime = now;
                    lastSampleBytes = bytesRead;
                }
            }

            // Send download ACK to server
            try {
                out.writeByte(ProtocolConstants.CMD_DOWNLOAD_ACK);
                out.flush();
            } catch (Exception ignored) {}
        }

        if (cancelled) throw new InterruptedException("Download cancelled");

        long duration = System.currentTimeMillis() - testStart;
        double finalAvgSpeed = (bytesRead * 8.0) / (Math.max(1, duration) / 1000.0) / 1_000_000.0;
        if (minSpeed == Double.MAX_VALUE) minSpeed = 0.0;

        return new SpeedTestResult(
                TestType.DOWNLOAD,
                testStart,
                config.getServerHost(),
                config.getServerPort(),
                bytesRead,
                duration,
                finalAvgSpeed,
                peakSpeed,
                minSpeed,
                0,
                0,
                samples
        );
    }

    private SpeedTestResult runUploadTest() throws Exception {
        long totalBytesToSend = config.getDataSizeBytes();
        List<SpeedSample> samples = new ArrayList<>();
        byte[] buffer = new byte[ProtocolConstants.BUFFER_SIZE];

        long testStart = System.currentTimeMillis();
        long bytesSent = 0;
        double peakSpeed = 0.0;
        double minSpeed = Double.MAX_VALUE;

        try (Socket socket = createConnectedSocket();
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), ProtocolConstants.BUFFER_SIZE));
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), ProtocolConstants.BUFFER_SIZE))) {

            out.writeByte(ProtocolConstants.CMD_UPLOAD_REQ);
            out.writeLong(totalBytesToSend);
            out.flush();

            byte resp = in.readByte();
            if (resp != ProtocolConstants.CMD_UPLOAD_READY) {
                throw new SpeedTestException("Server rejected upload request (OpCode: " + resp + ")");
            }

            long startTime = System.nanoTime();
            long lastSampleTime = startTime;
            long lastSampleBytes = 0;

            while (bytesSent < totalBytesToSend && !cancelled) {
                int toWrite = (int) Math.min(buffer.length, totalBytesToSend - bytesSent);
                out.write(buffer, 0, toWrite);
                bytesSent += toWrite;

                long now = System.nanoTime();
                long sampleDiff = now - lastSampleTime;

                if (sampleDiff >= ProtocolConstants.SAMPLE_INTERVAL_MS * 1_000_000L || bytesSent >= totalBytesToSend) {
                    long bytesDelta = bytesSent - lastSampleBytes;
                    double instantSpeedMbps = (bytesDelta * 8.0) / (sampleDiff / 1_000_000_000.0) / 1_000_000.0;
                    long totalElapsedNs = Math.max(1, now - startTime);
                    double avgSpeedMbps = (bytesSent * 8.0) / (totalElapsedNs / 1_000_000_000.0) / 1_000_000.0;
                    double progress = (double) bytesSent / totalBytesToSend;

                    peakSpeed = Math.max(peakSpeed, instantSpeedMbps);
                    if (instantSpeedMbps > 0) {
                        minSpeed = Math.min(minSpeed, instantSpeedMbps);
                    }

                    SpeedSample sample = new SpeedSample(
                            System.currentTimeMillis(),
                            bytesSent,
                            instantSpeedMbps,
                            avgSpeedMbps,
                            progress
                    );
                    samples.add(sample);

                    for (SpeedTestListener l : listeners) {
                        l.onTransferProgress(TestType.UPLOAD, sample);
                    }

                    lastSampleTime = now;
                    lastSampleBytes = bytesSent;
                }
            }
            out.flush();

            // Wait for server's final upload ACK
            byte ack = in.readByte();
            if (ack != ProtocolConstants.CMD_UPLOAD_ACK) {
                throw new SpeedTestException("Did not receive upload ACK from server.");
            }
            long serverReceivedBytes = in.readLong();
            long serverDurationMs = in.readLong();
        }

        if (cancelled) throw new InterruptedException("Upload cancelled");

        long duration = System.currentTimeMillis() - testStart;
        double finalAvgSpeed = (bytesSent * 8.0) / (Math.max(1, duration) / 1000.0) / 1_000_000.0;
        if (minSpeed == Double.MAX_VALUE) minSpeed = 0.0;

        return new SpeedTestResult(
                TestType.UPLOAD,
                testStart,
                config.getServerHost(),
                config.getServerPort(),
                bytesSent,
                duration,
                finalAvgSpeed,
                peakSpeed,
                minSpeed,
                0,
                0,
                samples
        );
    }

    private double calculateJitter(List<Double> rtts) {
        if (rtts.size() < 2) return 0.0;
        double sumDiff = 0.0;
        for (int i = 1; i < rtts.size(); i++) {
            sumDiff += Math.abs(rtts.get(i) - rtts.get(i - 1));
        }
        return sumDiff / (rtts.size() - 1);
    }

    private String parseErrorMessage(Exception e) {
        if (e instanceof java.net.ConnectException) {
            return "Connection refused. Ensure the NetPulse Server is running at " + config.getServerHost() + ":" + config.getServerPort() + ".";
        } else if (e instanceof java.net.UnknownHostException) {
            return "Unknown host '" + config.getServerHost() + "'. Check IP address.";
        } else if (e instanceof SocketTimeoutException) {
            return "Connection timed out. Server did not respond within " + (ProtocolConstants.SO_TIMEOUT_MS / 1000) + "s.";
        } else if (e instanceof SpeedTestException) {
            return e.getMessage();
        }
        return "Network error: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
    }
}
