package netpulse.util;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Utility functions for formatting bandwidth, sizes, times, and timestamps.
 */
public class FormatUtils {

    private static final DecimalFormat DF_SPEED = new DecimalFormat("#,##0.00");
    private static final DecimalFormat DF_LATENCY = new DecimalFormat("#,##0.1");
    private static final DecimalFormat DF_SIZE = new DecimalFormat("#,##0.0");
    private static final SimpleDateFormat DF_DATE = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /**
     * Formats speed in Mbps (Megabits per second).
     */
    public static String formatMbps(double mbps) {
        if (mbps < 0.01) return "0.00 Mbps";
        if (mbps >= 1000.0) {
            return DF_SPEED.format(mbps / 1000.0) + " Gbps";
        }
        return DF_SPEED.format(mbps) + " Mbps";
    }

    /**
     * Formats speed in MB/s (Megabytes per second).
     */
    public static String formatMBps(double mbPerSec) {
        if (mbPerSec < 0.01) return "0.00 MB/s";
        if (mbPerSec >= 1024.0) {
            return DF_SPEED.format(mbPerSec / 1024.0) + " GB/s";
        }
        return DF_SPEED.format(mbPerSec) + " MB/s";
    }

    /**
     * Formats byte size into human readable string (e.g. 10.5 MB).
     */
    public static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }

    /**
     * Formats milliseconds into duration string (e.g. "4.25 s" or "320 ms").
     */
    public static String formatDuration(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        }
        return String.format("%.2f s", millis / 1000.0);
    }

    /**
     * Formats latency / jitter in milliseconds.
     */
    public static String formatLatency(double ms) {
        if (ms < 0) return "N/A";
        return DF_LATENCY.format(ms) + " ms";
    }

    /**
     * Formats date to standard timestamp.
     */
    public static String formatDateTime(Date date) {
        if (date == null) return "";
        return DF_DATE.format(date);
    }

    /**
     * Formats timestamp in ms to standard timestamp.
     */
    public static String formatDateTime(long timestamp) {
        return formatDateTime(new Date(timestamp));
    }
}
