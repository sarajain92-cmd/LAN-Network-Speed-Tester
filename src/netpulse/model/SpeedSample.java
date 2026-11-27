package netpulse.model;

/**
 * Snapshot of bandwidth performance at a specific instant during a test.
 */
public class SpeedSample {

    private final long timestamp;
    private final long bytesSoFar;
    private final double instantSpeedMbps;
    private final double averageSpeedMbps;
    private final double progressFraction;

    public SpeedSample(long timestamp, long bytesSoFar, double instantSpeedMbps, double averageSpeedMbps, double progressFraction) {
        this.timestamp = timestamp;
        this.bytesSoFar = bytesSoFar;
        this.instantSpeedMbps = instantSpeedMbps;
        this.averageSpeedMbps = averageSpeedMbps;
        this.progressFraction = progressFraction;
    }

    public long getTimestamp() { return timestamp; }
    public long getBytesSoFar() { return bytesSoFar; }
    public double getInstantSpeedMbps() { return instantSpeedMbps; }
    public double getInstantSpeedMBps() { return instantSpeedMbps / 8.0; }
    public double getAverageSpeedMbps() { return averageSpeedMbps; }
    public double getAverageSpeedMBps() { return averageSpeedMbps / 8.0; }
    public double getProgressFraction() { return progressFraction; }
}
