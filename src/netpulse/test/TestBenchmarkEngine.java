package netpulse.test;

import netpulse.client.SpeedTestClient;
import netpulse.client.TestConfig;
import netpulse.history.HistoryManager;
import netpulse.model.HistoryRecord;
import netpulse.model.SpeedSample;
import netpulse.protocol.SpeedTestResult;
import netpulse.protocol.TestType;
import netpulse.server.SpeedTestServer;
import netpulse.ui.util.ReportExporter;
import netpulse.util.FormatUtils;

import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Automated end-to-end integration test for NetPulse Server & Client benchmark engine.
 */
public class TestBenchmarkEngine {

    public static void main(String[] args) {
        System.out.println(">>> Starting NetPulse Automated Integration Benchmark Test...");
        int testPort = 5299;
        SpeedTestServer server = new SpeedTestServer(testPort);

        try {
            // 1. Start Server
            System.out.println("[Step 1] Starting SpeedTestServer on port " + testPort + "...");
            server.start();
            System.out.println(" -> Server started successfully. Active: " + server.isRunning());

            // 2. Configure Client
            TestConfig config = new TestConfig();
            config.setServerHost("127.0.0.1");
            config.setServerPort(testPort);
            config.setDataSizeBytes(15L * 1024 * 1024); // 15 MB for quick verification
            config.setTestType(TestType.FULL);
            config.setPingCount(5);

            System.out.println("[Step 2] Launching SpeedTestClient for FULL benchmark (Ping + Download + Upload)...");
            SpeedTestClient client = new SpeedTestClient(config);

            CountDownLatch latch = new CountDownLatch(1);
            AtomicBoolean hasError = new AtomicBoolean(false);
            AtomicReference<SpeedTestResult> resultHolder = new AtomicReference<>();

            client.addListener(new SpeedTestClient.SpeedTestListener() {
                @Override
                public void onTestStarted(TestType type) {
                    System.out.println(" [Client] Test started: " + type.getDisplayName());
                }

                @Override
                public void onPingUpdate(int seq, int total, double currentPingMs, double avgPingMs, double jitterMs) {
                    System.out.printf(" [Client Ping] Seq %d/%d: RTT = %.2f ms, Avg = %.2f ms, Jitter = %.2f ms\n",
                            seq, total, currentPingMs, avgPingMs, jitterMs);
                }

                @Override
                public void onTransferProgress(TestType stage, SpeedSample sample) {
                    System.out.printf(" [Client %s Progress] %s @ %.2f Mbps (%.1f%%)\n",
                            stage.name(),
                            FormatUtils.formatBytes(sample.getBytesSoFar()),
                            sample.getInstantSpeedMbps(),
                            sample.getProgressFraction() * 100);
                }

                @Override
                public void onStageCompleted(TestType stage, SpeedTestResult stageResult) {
                    System.out.printf(" [Client Stage Done] %s: Avg Speed = %.2f Mbps, Peak = %.2f Mbps\n",
                            stage.getDisplayName(),
                            stageResult.getAverageSpeedMbps(),
                            stageResult.getPeakSpeedMbps());
                }

                @Override
                public void onTestCompleted(SpeedTestResult finalResult) {
                    System.out.println(" [Client Full Done] ALL BENCHMARK PHASES COMPLETED SUCCESSFULLY!");
                    resultHolder.set(finalResult);
                    latch.countDown();
                }

                @Override
                public void onError(String message, Throwable cause) {
                    System.err.println(" [Client Error] " + message);
                    if (cause != null) cause.printStackTrace();
                    hasError.set(true);
                    latch.countDown();
                }

                @Override
                public void onCancelled() {
                    System.out.println(" [Client Cancelled]");
                    latch.countDown();
                }
            });

            client.startAsync();

            boolean finished = latch.await(30, TimeUnit.SECONDS);
            if (!finished) {
                System.err.println("[FAIL] Test timed out after 30 seconds!");
                System.exit(1);
            }

            if (hasError.get() || resultHolder.get() == null) {
                System.err.println("[FAIL] Speed test encountered errors!");
                System.exit(1);
            }

            SpeedTestResult result = resultHolder.get();
            System.out.println("==================================================");
            System.out.println("           NETPULSE BENCHMARK RESULTS             ");
            System.out.println("==================================================");
            System.out.println(" Test Type:        " + result.getTestType().getDisplayName());
            System.out.println(" Target Server:    " + result.getServerAddress() + ":" + result.getServerPort());
            System.out.println(" Total Data:       " + FormatUtils.formatBytes(result.getTotalBytes()));
            System.out.println(" Total Duration:   " + FormatUtils.formatDuration(result.getDurationMillis()));
            System.out.println(" Average Speed:    " + FormatUtils.formatMbps(result.getAverageSpeedMbps()) + " (" + FormatUtils.formatMBps(result.getAverageSpeedMBps()) + ")");
            System.out.println(" Peak Speed:       " + FormatUtils.formatMbps(result.getPeakSpeedMbps()) + " (" + FormatUtils.formatMBps(result.getPeakSpeedMBps()) + ")");
            System.out.println(" Ping (Latency):   " + FormatUtils.formatLatency(result.getPingMs()));
            System.out.println(" Jitter:           " + FormatUtils.formatLatency(result.getJitterMs()));
            System.out.println("==================================================");

            // 3. Test History Persistence
            System.out.println("[Step 3] Testing HistoryManager persistence...");
            HistoryManager hm = new HistoryManager();
            hm.addRecord(result, "Verified Success");
            System.out.println(" -> Total history records stored: " + hm.getRecords().size());

            // 4. Test Report Generation (PNG & TXT)
            System.out.println("[Step 4] Testing ReportExporter image and text generation...");
            File outDir = new File("dist/test_reports");
            if (!outDir.exists()) outDir.mkdirs();

            File pngReport = new File(outDir, "NetPulse_Benchmark_Card.png");
            File txtReport = new File(outDir, "NetPulse_Benchmark_Summary.txt");

            ReportExporter.exportReportImage(result, pngReport);
            ReportExporter.exportReportText(result, txtReport);

            System.out.println(" -> Generated PNG certificate: " + pngReport.getAbsolutePath() + " (" + pngReport.length() + " bytes)");
            System.out.println(" -> Generated Text summary:    " + txtReport.getAbsolutePath() + " (" + txtReport.length() + " bytes)");

            System.out.println("\n>>> ALL TESTS PASSED WITH 100% SUCCESS! <<<");

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        } finally {
            server.stop();
            System.out.println("Server stopped. Clean exit.");
            System.exit(0);
        }
    }
}
