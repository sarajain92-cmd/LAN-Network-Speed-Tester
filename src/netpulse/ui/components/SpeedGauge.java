package netpulse.ui.components;

import netpulse.ui.theme.ModernTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Animated radial speedometer gauge displaying live throughput.
 */
public class SpeedGauge extends JComponent {

    private double currentSpeed = 0.0;
    private double maxScaleSpeed = 1000.0; // Dynamic scale (up to 1000 Mbps / 1 Gbps)
    private String unitLabel = "Mbps";
    private String statusText = "READY";
    private Color arcColor = ModernTheme.ACCENT_CYAN;

    public SpeedGauge() {
        setPreferredSize(new Dimension(280, 240));
        setMinimumSize(new Dimension(200, 180));
    }

    public void setSpeed(double speed, String unit) {
        this.currentSpeed = Math.max(0.0, speed);
        this.unitLabel = unit;

        // Auto-scale max gauge limit
        if (this.currentSpeed > maxScaleSpeed * 0.9) {
            maxScaleSpeed = Math.max(maxScaleSpeed * 1.5, currentSpeed * 1.25);
        } else if (this.currentSpeed < maxScaleSpeed * 0.3 && maxScaleSpeed > 100.0) {
            maxScaleSpeed = Math.max(100.0, maxScaleSpeed * 0.7);
        }

        repaint();
    }

    public void setStatusText(String text) {
        this.statusText = text;
        repaint();
    }

    public void setArcColor(Color color) {
        this.arcColor = color;
        repaint();
    }

    public void reset() {
        this.currentSpeed = 0.0;
        this.statusText = "READY";
        this.maxScaleSpeed = 1000.0;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        double cx = w / 2.0;
        double cy = h * 0.62;
        double radius = Math.min(w * 0.42, h * 0.45);

        // Angle span: 210 deg to -30 deg (240 deg arc)
        double startAngle = 210.0;
        double totalSpan = 240.0;

        // 1. Background Track Arc
        float strokeWidth = (float) (radius * 0.12);
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(51, 65, 85, 140));
        g2.draw(new Arc2D.Double(cx - radius, cy - radius, radius * 2, radius * 2, startAngle, -totalSpan, Arc2D.OPEN));

        // 2. Active Speed Arc
        double ratio = Math.min(1.0, currentSpeed / maxScaleSpeed);
        double activeSpan = totalSpan * ratio;

        if (activeSpan > 0.5) {
            GradientPaint gp = new GradientPaint(
                    (float) (cx - radius), (float) cy, arcColor,
                    (float) (cx + radius), (float) (cy - radius), new Color(139, 92, 246)
            );
            g2.setPaint(gp);
            g2.draw(new Arc2D.Double(cx - radius, cy - radius, radius * 2, radius * 2, startAngle, -activeSpan, Arc2D.OPEN));
        }

        // 3. Tick Marks
        int ticks = 8;
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i <= ticks; i++) {
            double tickRatio = (double) i / ticks;
            double tickAngleDeg = startAngle - (totalSpan * tickRatio);
            double tickAngleRad = Math.toRadians(tickAngleDeg);

            double r1 = radius - strokeWidth * 0.8;
            double r2 = radius - strokeWidth * 1.5;

            double x1 = cx + r1 * Math.cos(tickAngleRad);
            double y1 = cy - r1 * Math.sin(tickAngleRad);
            double x2 = cx + r2 * Math.cos(tickAngleRad);
            double y2 = cy - r2 * Math.sin(tickAngleRad);

            if (tickRatio <= ratio) {
                g2.setColor(arcColor);
            } else {
                g2.setColor(new Color(100, 116, 139));
            }
            g2.draw(new Line2D.Double(x1, y1, x2, y2));
        }

        // 4. Digital Speed Readout (Large bold font)
        String speedStr = String.format("%.2f", currentSpeed);
        g2.setFont(new Font("Segoe UI", Font.BOLD, (int) (radius * 0.38)));
        g2.setColor(ModernTheme.TEXT_PRIMARY);
        FontMetrics fm = g2.getFontMetrics();
        int speedStrW = fm.stringWidth(speedStr);
        g2.drawString(speedStr, (int) (cx - speedStrW / 2.0), (int) (cy - radius * 0.05));

        // 5. Unit Label (e.g. Mbps)
        g2.setFont(new Font("Segoe UI", Font.BOLD, (int) (radius * 0.16)));
        g2.setColor(arcColor);
        FontMetrics fmUnit = g2.getFontMetrics();
        int unitW = fmUnit.stringWidth(unitLabel);
        g2.drawString(unitLabel, (int) (cx - unitW / 2.0), (int) (cy + radius * 0.20));

        // 6. Status text (e.g. DOWNLOADING / UPLOADING / READY)
        g2.setFont(new Font("Segoe UI", Font.BOLD, (int) (radius * 0.14)));
        g2.setColor(ModernTheme.TEXT_MUTED);
        FontMetrics fmStatus = g2.getFontMetrics();
        int statusW = fmStatus.stringWidth(statusText);
        g2.drawString(statusText, (int) (cx - statusW / 2.0), (int) (cy + radius * 0.42));

        g2.dispose();
    }
}
