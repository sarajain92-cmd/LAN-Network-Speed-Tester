package netpulse.protocol;

/**
 * Types of benchmark tests supported by NetPulse.
 */
public enum TestType {
    PING("Latency & Jitter (Ping)"),
    DOWNLOAD("Download Speed"),
    UPLOAD("Upload Speed"),
    FULL("Full Benchmark (Ping + Down + Up)");

    private final String displayName;

    TestType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
