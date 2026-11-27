package netpulse.ui.util;

import netpulse.model.SpeedSample;
import netpulse.protocol.SpeedTestResult;
import netpulse.ui.theme.ModernTheme;
import netpulse.util.FormatUtils;
import netpulse.util.IconGenerator;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Generates and exports shareable graphical benchmark report cards and text summaries.
 */
public class ReportExporter {

    public static BufferedImage createReportCardImage(SpeedTestResult result) {
        int w = 720;
        int h = 460;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. Background
        g2.setColor(new Color(15, 23, 42));
        g2.fillRect(0, 0, w, h);

        // Subtle gradient background glow
        g2.setPaint(new GradientPaint(
                0, 0, new Color(30, 41, 59),
                w, h, new Color(15, 23, 42)
        ));
        g2.fillRoundRect(12, 12, w - 24, h - 24, 20, 20);

        // Border
        g2.setColor(new Color(51, 65, 85));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(12, 12, w - 24, h - 24, 20, 20);

        // 2. Header
        BufferedImage miniLogo = IconGenerator.createLogo(42);
        g2.drawImage(miniLogo, 30, 28, null);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 20));
        g2.setColor(ModernTheme.TEXT_PRIMARY);
        g2.drawString("NetPulse LAN Speed Tester", 82, 46);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g2.setColor(ModernTheme.TEXT_MUTED);
        g2.drawString("Gigabit LAN Performance Benchmark Certificate", 82, 64);

        // Date & Server info on right side
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2.setColor(ModernTheme.TEXT_SECONDARY);
        String dateStr = FormatUtils.formatDateTime(result.getTimestamp());
        String srvStr = "Server: " + result.getServerAddress() + ":" + result.getServerPort();
        g2.drawString(dateStr, w - 220, 44);
        g2.drawString(srvStr, w - 220, 62);

        // Divider
        g2.setColor(new Color(51, 65, 85, 120));
        g2.drawLine(30, 85, w - 30, 85);

        // 3. Primary Metrics Cards (3 columns)
        int cardY = 100;
        int cardW = 200;
        int cardH = 110;

        // Card 1: Download
        drawMetricBox(g2, 30, cardY, cardW, cardH, "DOWNLOAD SPEED",
                FormatUtils.formatMbps(result.getAverageSpeedMbps()),
                "Peak: " + FormatUtils.formatMbps(result.getPeakSpeedMbps()),
                ModernTheme.ACCENT_CYAN);

        // Card 2: Upload
        drawMetricBox(g2, 260, cardY, cardW, cardH, "DATA TRANSFERRED",
                FormatUtils.formatBytes(result.getTotalBytes()),
                "Duration: " + FormatUtils.formatDuration(result.getDurationMillis()),
                ModernTheme.ACCENT_GREEN);

        // Card 3: Ping & Jitter
        drawMetricBox(g2, 490, cardY, cardW, cardH, "LATENCY & JITTER",
                FormatUtils.formatLatency(result.getPingMs()),
                "Jitter: " + FormatUtils.formatLatency(result.getJitterMs()),
                ModernTheme.ACCENT_AMBER);

        // 4. Embedded Speed Graph
        int graphX = 30;
        int graphY = 230;
        int graphW = w - 60;
        int graphH = 160;

        g2.setColor(new Color(24, 33, 49));
        g2.fillRoundRect(graphX, graphY, graphW, graphH, 12, 12);
        g2.setColor(new Color(51, 65, 85));
        g2.drawRoundRect(graphX, graphY, graphW, graphH, 12, 12);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(ModernTheme.TEXT_MUTED);
        g2.drawString("THROUGHPUT GRAPH OVER TEST DURATION", graphX + 16, graphY + 22);

        List<SpeedSample> samples = result.getSamples();
        if (samples != null && samples.size() >= 2) {
            int plotX = graphX + 20;
            int plotY = graphY + 36;
            int plotW = graphW - 40;
            int plotH = graphH - 50;

            double maxSpd = result.getPeakSpeedMbps() > 0 ? result.getPeakSpeedMbps() * 1.15 : 10.0;

            Path2D.Double path = new Path2D.Double();
            Path2D.Double area = new Path2D.Double();
            area.moveTo(plotX, plotY + plotH);

            for (int i = 0; i < samples.size(); i++) {
                SpeedSample s = samples.get(i);
                double normX = (double) i / (samples.size() - 1);
                double normY = Math.min(1.0, s.getInstantSpeedMbps() / maxSpd);
                double x = plotX + normX * plotW;
                double y = plotY + plotH - (normY * plotH);

                if (i == 0) {
                    path.moveTo(x, y);
                    area.lineTo(x, y);
                } else {
                    path.lineTo(x, y);
                    area.lineTo(x, y);
                }
            }

            area.lineTo(plotX + plotW, plotY + plotH);
            area.closePath();

            g2.setPaint(new GradientPaint(0, plotY, new Color(0, 242, 254, 80), 0, plotY + plotH, new Color(0, 242, 254, 0)));
            g2.fill(area);

            g2.setColor(ModernTheme.ACCENT_CYAN);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
        }

        // 5. Footer watermark
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g2.setColor(ModernTheme.TEXT_MUTED);
        g2.drawString("NetPulse Speed Suite  |  Individual Project Submission  |  Verified Network Transfer Benchmark", 32, h - 22);

        g2.dispose();
        return img;
    }

    private static void drawMetricBox(Graphics2D g2, int x, int y, int w, int h, String title, String val, String sub, Color accent) {
        g2.setColor(new Color(24, 33, 49));
        g2.fillRoundRect(x, y, w, h, 12, 12);
        g2.setColor(new Color(51, 65, 85));
        g2.drawRoundRect(x, y, w, h, 12, 12);

        g2.setColor(accent);
        g2.fillRoundRect(x + 14, y, 24, 3, 2, 2);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g2.setColor(ModernTheme.TEXT_MUTED);
        g2.drawString(title, x + 14, y + 22);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 20));
        g2.setColor(ModernTheme.TEXT_PRIMARY);
        g2.drawString(val, x + 14, y + 54);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2.setColor(ModernTheme.TEXT_SECONDARY);
        g2.drawString(sub, x + 14, y + 84);
    }

    public static void exportReportImage(SpeedTestResult result, File file) throws IOException {
        BufferedImage image = createReportCardImage(result);
        ImageIO.write(image, "PNG", file);
    }

    public static void exportReportText(SpeedTestResult result, File file) throws IOException {
        try (FileWriter fw = new FileWriter(file)) {
            fw.write("=====================================================\n");
            fw.write("         NETPULSE LAN SPEED TEST BENCHMARK REPORT    \n");
            fw.write("=====================================================\n\n");
            fw.write("Date & Time:        " + FormatUtils.formatDateTime(result.getTimestamp()) + "\n");
            fw.write("Test Type:          " + result.getTestType().getDisplayName() + "\n");
            fw.write("Target Server:      " + result.getServerAddress() + ":" + result.getServerPort() + "\n\n");
            fw.write("-------------------- METRICS ------------------------\n");
            fw.write("Average Speed:      " + FormatUtils.formatMbps(result.getAverageSpeedMbps()) + " (" + FormatUtils.formatMBps(result.getAverageSpeedMBps()) + ")\n");
            fw.write("Peak Speed:         " + FormatUtils.formatMbps(result.getPeakSpeedMbps()) + " (" + FormatUtils.formatMBps(result.getPeakSpeedMBps()) + ")\n");
            fw.write("Minimum Speed:      " + FormatUtils.formatMbps(result.getMinSpeedMbps()) + "\n");
            fw.write("Ping / Latency:     " + FormatUtils.formatLatency(result.getPingMs()) + "\n");
            fw.write("Jitter:             " + FormatUtils.formatLatency(result.getJitterMs()) + "\n");
            fw.write("Data Transferred:   " + FormatUtils.formatBytes(result.getTotalBytes()) + " (" + result.getTotalBytes() + " bytes)\n");
            fw.write("Total Duration:     " + FormatUtils.formatDuration(result.getDurationMillis()) + "\n\n");
            fw.write("=====================================================\n");
            fw.write("Report generated by NetPulse LAN Speed Tester v1.0.0\n");
        }
    }
}
