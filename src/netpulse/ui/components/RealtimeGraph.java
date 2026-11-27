package netpulse.ui.components;

import netpulse.model.SpeedSample;
import netpulse.ui.theme.ModernTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Dynamic real-time speed chart displaying bandwidth performance over time.
 */
public class RealtimeGraph extends JComponent {

    private final List<SpeedSample> samples = Collections.synchronizedList(new ArrayList<>());
    private double maxSeenSpeed = 10.0;
    private Color lineColor = ModernTheme.ACCENT_CYAN;
    private Color fillColor = new Color(0, 242, 254, 40);
    private String unitLabel = "Mbps";
    private boolean useMBps = false;

    public RealtimeGraph() {
        setPreferredSize(new Dimension(480, 200));
        setMinimumSize(new Dimension(300, 150));
    }

    public void addSample(SpeedSample sample) {
        samples.add(sample);
        double speed = useMBps ? sample.getInstantSpeedMBps() : sample.getInstantSpeedMbps();
        if (speed > maxSeenSpeed) {
            maxSeenSpeed = speed * 1.15;
        }
        repaint();
    }

    public void setUnit(boolean isMBps) {
        this.useMBps = isMBps;
        this.unitLabel = isMBps ? "MB/s" : "Mbps";
        repaint();
    }

    public void setChartColor(Color line, Color fill) {
        this.lineColor = line;
        this.fillColor = fill;
        repaint();
    }

    public void clear() {
        samples.clear();
        maxSeenSpeed = 10.0;
        repaint();
    }

    public List<SpeedSample> getSamples() {
        return new ArrayList<>(samples);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Background
        g2.setColor(new Color(15, 23, 42));
        g2.fillRect(0, 0, w, h);

        int padLeft = 55;
        int padRight = 20;
        int padTop = 25;
        int padBottom = 30;

        int graphW = Math.max(10, w - padLeft - padRight);
        int graphH = Math.max(10, h - padTop - padBottom);

        // 1. Grid Lines and Y-Axis Labels
        int gridDivisions = 4;
        g2.setFont(ModernTheme.FONT_SMALL);
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i <= gridDivisions; i++) {
            float y = padTop + (graphH * (float) (gridDivisions - i) / gridDivisions);
            double val = (maxSeenSpeed * i) / gridDivisions;

            // Grid line
            g2.setColor(new Color(51, 65, 85, 90));
            g2.drawLine(padLeft, (int) y, padLeft + graphW, (int) y);

            // Label
            g2.setColor(ModernTheme.TEXT_MUTED);
            String label = String.format("%.0f", val);
            int lw = fm.stringWidth(label);
            g2.drawString(label, padLeft - lw - 8, (int) y + 4);
        }

        // Unit indicator at top left
        g2.setColor(ModernTheme.TEXT_SECONDARY);
        g2.drawString("(" + unitLabel + ")", padLeft, padTop - 8);

        // 2. Plot Speed Line & Gradient Area
        synchronized (samples) {
            int n = samples.size();
            if (n >= 2) {
                Path2D.Double linePath = new Path2D.Double();
                Path2D.Double areaPath = new Path2D.Double();

                areaPath.moveTo(padLeft, padTop + graphH);

                for (int i = 0; i < n; i++) {
                    SpeedSample s = samples.get(i);
                    double spd = useMBps ? s.getInstantSpeedMBps() : s.getInstantSpeedMbps();
                    double normX = (double) i / (n - 1);
                    double normY = Math.min(1.0, spd / Math.max(1.0, maxSeenSpeed));

                    double x = padLeft + normX * graphW;
                    double y = padTop + graphH - (normY * graphH);

                    if (i == 0) {
                        linePath.moveTo(x, y);
                        areaPath.lineTo(x, y);
                    } else {
                        linePath.lineTo(x, y);
                        areaPath.lineTo(x, y);
                    }
                }

                areaPath.lineTo(padLeft + graphW, padTop + graphH);
                areaPath.closePath();

                // Fill area gradient
                GradientPaint areaGrad = new GradientPaint(
                        0, padTop, fillColor,
                        0, padTop + graphH, new Color(0, 0, 0, 0)
                );
                g2.setPaint(areaGrad);
                g2.fill(areaPath);

                // Draw curve
                g2.setPaint(lineColor);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(linePath);

                // Highlight latest point
                SpeedSample latest = samples.get(n - 1);
                double latestSpd = useMBps ? latest.getInstantSpeedMBps() : latest.getInstantSpeedMbps();
                double lastNormY = Math.min(1.0, latestSpd / Math.max(1.0, maxSeenSpeed));
                double lastX = padLeft + graphW;
                double lastY = padTop + graphH - (lastNormY * graphH);

                g2.setColor(Color.WHITE);
                g2.fillOval((int) (lastX - 4), (int) (lastY - 4), 8, 8);
                g2.setColor(lineColor);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval((int) (lastX - 6), (int) (lastY - 6), 12, 12);
            } else if (n == 0) {
                // Empty state text
                g2.setFont(ModernTheme.FONT_REGULAR);
                g2.setColor(ModernTheme.TEXT_MUTED);
                String msg = "Awaiting benchmark data...";
                int mw = g2.getFontMetrics().stringWidth(msg);
                g2.drawString(msg, padLeft + (graphW - mw) / 2, padTop + graphH / 2);
            }
        }

        // X-Axis Baseline
        g2.setColor(new Color(71, 85, 105));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(padLeft, padTop + graphH, padLeft + graphW, padTop + graphH);

        // X-Axis Time Labels
        g2.setFont(ModernTheme.FONT_SMALL);
        g2.setColor(ModernTheme.TEXT_MUTED);
        g2.drawString("0s", padLeft, padTop + graphH + 18);
        g2.drawString("Progress Elapsed \u2192", padLeft + graphW / 2 - 40, padTop + graphH + 18);
        g2.drawString("100%", padLeft + graphW - 25, padTop + graphH + 18);

        g2.dispose();
    }
}
