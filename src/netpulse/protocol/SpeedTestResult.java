package netpulse.protocol;

import netpulse.model.SpeedSample;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores comprehensive results from a completed speed test.
 */
public class SpeedTestResult {

    private final TestType testType;
    private final long timestamp;
    private final String serverAddress;
    private final int serverPort;
    private final long totalBytes;
    private final long durationMillis;
    private final double averageSpeedMbps;
    private final double peakSpeedMbps;
    private final double minSpeedMbps;
    private final double pingMs;
    private final double jitterMs;
    private final List<SpeedSample> samples;

    public SpeedTestResult(
            TestType testType,
            long timestamp,
            String serverAddress,
            int serverPort,
            long totalBytes,
            long durationMillis,
            double averageSpeedMbps,
            double peakSpeedMbps,
            double minSpeedMbps,
            double pingMs,
            double jitterMs,
            List<SpeedSample> samples
    ) {
        this.testType = testType;
        this.timestamp = timestamp;
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.totalBytes = totalBytes;
        this.durationMillis = durationMillis;
        this.averageSpeedMbps = averageSpeedMbps;
        this.peakSpeedMbps = peakSpeedMbps;
        this.minSpeedMbps = minSpeedMbps;
        this.pingMs = pingMs;
        this.jitterMs = jitterMs;
        this.samples = samples != null ? new ArrayList<>(samples) : new ArrayList<>();
    }

    public TestType getTestType() { return testType; }
    public long getTimestamp() { return timestamp; }
    public String getServerAddress() { return serverAddress; }
    public int getServerPort() { return serverPort; }
    public long getTotalBytes() { return totalBytes; }
    public long getDurationMillis() { return durationMillis; }
    public double getAverageSpeedMbps() { return averageSpeedMbps; }
    public double getAverageSpeedMBps() { return averageSpeedMbps / 8.0; }
    public double getPeakSpeedMbps() { return peakSpeedMbps; }
    public double getPeakSpeedMBps() { return peakSpeedMbps / 8.0; }
    public double getMinSpeedMbps() { return minSpeedMbps; }
    public double getMinSpeedMBps() { return minSpeedMbps / 8.0; }
    public double getPingMs() { return pingMs; }
    public double getJitterMs() { return jitterMs; }
    public List<SpeedSample> getSamples() { return samples; }
}
