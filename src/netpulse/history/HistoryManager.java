package netpulse.history;

import netpulse.model.HistoryRecord;
import netpulse.protocol.SpeedTestResult;

import java.io.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages persistent storage of test history to disk (CSV/file).
 */
public class HistoryManager {

    private static final String CSV_HEADER = "id,timestamp,testType,serverAddress,serverPort,totalBytes,durationMillis,avgSpeedMbps,peakSpeedMbps,pingMs,jitterMs,status";
    private final File historyFile;
    private final List<HistoryRecord> records = new CopyOnWriteArrayList<>();

    public HistoryManager() {
        String userHome = System.getProperty("user.home");
        File appDir = new File(userHome, ".netpulse");
        if (!appDir.exists()) {
            appDir.mkdirs();
        }
        this.historyFile = new File(appDir, "test_history.csv");
        loadHistory();
    }

    public synchronized void loadHistory() {
        records.clear();
        if (!historyFile.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(historyFile))) {
            String line = reader.readLine(); // Header
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                HistoryRecord record = HistoryRecord.fromCsvLine(line);
                if (record != null) {
                    records.add(record);
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to load history: " + e.getMessage());
        }
    }

    public synchronized void saveHistory() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile))) {
            writer.write(CSV_HEADER);
            writer.newLine();
            for (HistoryRecord record : records) {
                writer.write(record.toCsvLine());
                writer.newLine();
            }
        } catch (Exception e) {
            System.err.println("Failed to save history: " + e.getMessage());
        }
    }

    public void addRecord(SpeedTestResult result, String status) {
        String id = "NP-" + System.currentTimeMillis() % 1000000;
        HistoryRecord rec = new HistoryRecord(
                id,
                result.getTimestamp(),
                result.getTestType(),
                result.getServerAddress(),
                result.getServerPort(),
                result.getTotalBytes(),
                result.getDurationMillis(),
                result.getAverageSpeedMbps(),
                result.getPeakSpeedMbps(),
                result.getPingMs(),
                result.getJitterMs(),
                status
        );
        records.add(0, rec); // Newest first
        saveHistory();
    }

    public List<HistoryRecord> getRecords() {
        return Collections.unmodifiableList(records);
    }

    public synchronized void clearHistory() {
        records.clear();
        if (historyFile.exists()) {
            historyFile.delete();
        }
    }

    public void exportToCsv(File targetFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile))) {
            writer.write("Test ID,Date Time,Test Type,Server Host,Port,Total Data (Bytes),Duration (ms),Avg Speed (Mbps),Peak Speed (Mbps),Ping (ms),Jitter (ms),Status");
            writer.newLine();
            for (HistoryRecord rec : records) {
                writer.write(String.format("%s,%s,%s,%s,%d,%d,%d,%.2f,%.2f,%.2f,%.2f,%s",
                        rec.getId(),
                        netpulse.util.FormatUtils.formatDateTime(rec.getTimestamp()),
                        rec.getTestType() != null ? rec.getTestType().getDisplayName() : "",
                        rec.getServerAddress(),
                        rec.getServerPort(),
                        rec.getTotalBytes(),
                        rec.getDurationMillis(),
                        rec.getAvgSpeedMbps(),
                        rec.getPeakSpeedMbps(),
                        rec.getPingMs(),
                        rec.getJitterMs(),
                        rec.getStatus()
                ));
                writer.newLine();
            }
        }
    }
}
