package netpulse.server;

import netpulse.protocol.ProtocolConstants;
import netpulse.util.NetworkUtils;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.*;

/**
 * Multi-threaded TCP Speed Test Server engine.
 */
public class SpeedTestServer {

    public interface ServerListener {
        void onServerStarted(int port, List<NetworkUtils.InterfaceInfo> interfaces);
        void onServerStopped();
        void onClientConnected(String clientAddress);
        void onClientDisconnected(String clientAddress);
        void onTransferProgress(String clientAddress, String mode, long bytesTransferred, double speedMbps);
        void onTransferCompleted(String clientAddress, String mode, long totalBytes, double avgSpeedMbps, long durationMs);
        void onServerError(String message, Throwable cause);
    }

    private int port;
    private ServerSocket serverSocket;
    private ExecutorService clientThreadPool;
    private Thread acceptThread;
    private volatile boolean running = false;
    private final List<ServerListener> listeners = new CopyOnWriteArrayList<>();
    private final Set<ClientHandler> activeHandlers = Collections.synchronizedSet(new HashSet<>());

    public SpeedTestServer() {
        this(ProtocolConstants.DEFAULT_PORT);
    }

    public SpeedTestServer(int port) {
        this.port = port;
    }

    public void addListener(ServerListener listener) {
        listeners.add(listener);
    }

    public void removeListener(ServerListener listener) {
        listeners.remove(listener);
    }

    public synchronized void start() throws IOException {
        if (running) return;

        serverSocket = new ServerSocket(port);
        running = true;
        clientThreadPool = Executors.newCachedThreadPool();

        acceptThread = new Thread(() -> {
            while (running && !serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    activeHandlers.add(handler);
                    clientThreadPool.submit(() -> {
                        try {
                            handler.run();
                        } finally {
                            activeHandlers.remove(handler);
                        }
                    });
                } catch (IOException e) {
                    if (running) {
                        notifyServerError("Accept error: " + e.getMessage(), e);
                    }
                }
            }
        }, "NetPulse-Server-Acceptor");
        acceptThread.start();

        List<NetworkUtils.InterfaceInfo> interfaces = NetworkUtils.getLocalIPv4Addresses();
        for (ServerListener l : listeners) {
            l.onServerStarted(port, interfaces);
        }
    }

    public synchronized void stop() {
        if (!running) return;
        running = false;

        // Close all active client connections
        synchronized (activeHandlers) {
            for (ClientHandler handler : activeHandlers) {
                handler.close();
            }
            activeHandlers.clear();
        }

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}

        if (clientThreadPool != null) {
            clientThreadPool.shutdownNow();
        }

        for (ServerListener l : listeners) {
            l.onServerStopped();
        }
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        if (!running) {
            this.port = port;
        }
    }

    public int getActiveClientCount() {
        return activeHandlers.size();
    }

    // Callback forwarders
    void notifyClientConnected(String clientAddress) {
        for (ServerListener l : listeners) {
            l.onClientConnected(clientAddress);
        }
    }

    void notifyClientDisconnected(String clientAddress) {
        for (ServerListener l : listeners) {
            l.onClientDisconnected(clientAddress);
        }
    }

    void notifyTransferProgress(String clientAddress, String mode, long bytesTransferred, double speedMbps) {
        for (ServerListener l : listeners) {
            l.onTransferProgress(clientAddress, mode, bytesTransferred, speedMbps);
        }
    }

    void notifyTransferCompleted(String clientAddress, String mode, long totalBytes, double avgSpeedMbps, long durationMs) {
        for (ServerListener l : listeners) {
            l.onTransferCompleted(clientAddress, mode, totalBytes, avgSpeedMbps, durationMs);
        }
    }

    void notifyServerError(String message, Throwable cause) {
        for (ServerListener l : listeners) {
            l.onServerError(message, cause);
        }
    }

    public static void main(String[] args) {
        int port = ProtocolConstants.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {}
        }

        SpeedTestServer server = new SpeedTestServer(port);
        server.addListener(new ServerListener() {
            @Override
            public void onServerStarted(int port, List<NetworkUtils.InterfaceInfo> interfaces) {
                System.out.println("==================================================");
                System.out.println(" NetPulse Speed Test Server Started on port " + port);
                System.out.println(" Detected IPv4 Interfaces:");
                for (NetworkUtils.InterfaceInfo info : interfaces) {
                    System.out.println("   -> " + info.getIpAddress() + " (" + info.getDisplayName() + ")");
                }
                System.out.println("==================================================");
            }

            @Override
            public void onServerStopped() {
                System.out.println("NetPulse Server stopped.");
            }

            @Override
            public void onClientConnected(String clientAddress) {
                System.out.println("[+] Client connected: " + clientAddress);
            }

            @Override
            public void onClientDisconnected(String clientAddress) {
                System.out.println("[-] Client disconnected: " + clientAddress);
            }

            @Override
            public void onTransferProgress(String clientAddress, String mode, long bytesTransferred, double speedMbps) {
                System.out.printf("[%s] %s: %s @ %.2f Mbps\n", clientAddress, mode,
                        netpulse.util.FormatUtils.formatBytes(bytesTransferred), speedMbps);
            }

            @Override
            public void onTransferCompleted(String clientAddress, String mode, long totalBytes, double avgSpeedMbps, long durationMs) {
                System.out.printf("[DONE] %s: %s in %d ms (Avg: %.2f Mbps)\n", mode,
                        netpulse.util.FormatUtils.formatBytes(totalBytes), durationMs, avgSpeedMbps);
            }

            @Override
            public void onServerError(String message, Throwable cause) {
                System.err.println("[ERROR] " + message);
            }
        });

        try {
            server.start();
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }
}
