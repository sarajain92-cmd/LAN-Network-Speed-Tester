package netpulse.model;

import netpulse.protocol.TestType;
import netpulse.util.FormatUtils;

import java.io.Serializable;

/**
 * Data model for a test history record.
 */
public class HistoryRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private long timestamp;
    private TestType testType;
    private String serverAddress;
    private int serverPort;
    private long totalBytes;
    private long durationMillis;
    private double avgSpeedMbps;
    private double peakSpeedMbps;
    private double pingMs;
    private double jitterMs;
    private String status;

    public HistoryRecord() {}

    public HistoryRecord(
            String id,
            long timestamp,
            TestType testType,
            String serverAddress,
            int serverPort,
            long totalBytes,
            long durationMillis,
            double avgSpeedMbps,
            double peakSpeedMbps,
            double pingMs,
            double jitterMs,
            String status
    ) {
        this.id = id;
        this.timestamp = timestamp;
        this.testType = testType;
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.totalBytes = totalBytes;
        this.durationMillis = durationMillis;
        this.avgSpeedMbps = avgSpeedMbps;
        this.peakSpeedMbps = peakSpeedMbps;
        this.pingMs = pingMs;
        this.jitterMs = jitterMs;
        this.status = status;
    }

    public String getId() { return id; }
    public long getTimestamp() { return timestamp; }
    public TestType getTestType() { return testType; }
    public String getServerAddress() { return serverAddress; }
    public int getServerPort() { return serverPort; }
    public long getTotalBytes() { return totalBytes; }
    public long getDurationMillis() { return durationMillis; }
    public double getAvgSpeedMbps() { return avgSpeedMbps; }
    public double getAvgSpeedMBps() { return avgSpeedMbps / 8.0; }
    public double getPeakSpeedMbps() { return peakSpeedMbps; }
    public double getPeakSpeedMBps() { return peakSpeedMbps / 8.0; }
    public double getPingMs() { return pingMs; }
    public double getJitterMs() { return jitterMs; }
    public String getStatus() { return status; }

    /**
     * Converts to CSV line.
     */
    public String toCsvLine() {
        return String.format("%s,%d,%s,%s,%d,%d,%d,%.2f,%.2f,%.2f,%.2f,%s",
                escapeCsv(id),
                timestamp,
                testType != null ? testType.name() : "",
                escapeCsv(serverAddress),
                serverPort,
                totalBytes,
                durationMillis,
                avgSpeedMbps,
                peakSpeedMbps,
                pingMs,
                jitterMs,
                escapeCsv(status)
        );
    }

    /**
     * Parses from CSV line.
     */
    public static HistoryRecord fromCsvLine(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < 12) return null;
        try {
            String id = parts[0];
            long timestamp = Long.parseLong(parts[1]);
            TestType testType = TestType.valueOf(parts[2]);
            String serverAddress = parts[3];
            int serverPort = Integer.parseInt(parts[4]);
            long totalBytes = Long.parseLong(parts[5]);
            long durationMillis = Long.parseLong(parts[6]);
            double avgSpeedMbps = Double.parseDouble(parts[7]);
            double peakSpeedMbps = Double.parseDouble(parts[8]);
            double pingMs = Double.parseDouble(parts[9]);
            double jitterMs = Double.parseDouble(parts[10]);
            String status = parts[11];
            return new HistoryRecord(id, timestamp, testType, serverAddress, serverPort,
                    totalBytes, durationMillis, avgSpeedMbps, peakSpeedMbps, pingMs, jitterMs, status);
        } catch (Exception e) {
            return null;
        }
    }

    private static String escapeCsv(String val) {
        if (val == null) return "";
        return val.replace(",", ";");
    }
}
