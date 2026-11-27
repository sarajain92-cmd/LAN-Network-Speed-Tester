package netpulse.client;

import netpulse.protocol.ProtocolConstants;
import netpulse.protocol.TestType;

/**
 * Configuration options for a speed test run.
 */
public class TestConfig {

    public enum SpeedUnit {
        MBPS("Mbps (Megabits/sec)"),
        MB_PER_SEC("MB/s (Megabytes/sec)");

        private final String label;

        SpeedUnit(String label) {
            this.label = label;
        }

        public String getLabel() { return label; }
    }

    private String serverHost = "127.0.0.1";
    private int serverPort = ProtocolConstants.DEFAULT_PORT;
    private TestType testType = TestType.FULL;
    private long dataSizeBytes = 100L * 1024 * 1024; // Default 100 MB
    private SpeedUnit unit = SpeedUnit.MBPS;
    private int pingCount = 10;

    public TestConfig() {}

    public String getServerHost() { return serverHost; }
    public void setServerHost(String serverHost) { this.serverHost = serverHost; }

    public int getServerPort() { return serverPort; }
    public void setServerPort(int serverPort) { this.serverPort = serverPort; }

    public TestType getTestType() { return testType; }
    public void setTestType(TestType testType) { this.testType = testType; }

    public long getDataSizeBytes() { return dataSizeBytes; }
    public void setDataSizeBytes(long dataSizeBytes) { this.dataSizeBytes = dataSizeBytes; }

    public SpeedUnit getUnit() { return unit; }
    public void setUnit(SpeedUnit unit) { this.unit = unit; }

    public int getPingCount() { return pingCount; }
    public void setPingCount(int pingCount) { this.pingCount = pingCount; }
}
