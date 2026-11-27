package netpulse.ui.components;

import netpulse.ui.theme.ModernTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Animated gradient progress bar.
 */
public class ModernProgressBar extends JComponent {

    private double progress = 0.0; // 0.0 to 1.0
    private Color progressColor = ModernTheme.ACCENT_CYAN;
    private String statusMessage = "";

    public ModernProgressBar() {
        setPreferredSize(new Dimension(300, 24));
        setMinimumSize(new Dimension(200, 20));
    }

    public void setProgress(double progress, String statusMessage) {
        this.progress = Math.max(0.0, Math.min(1.0, progress));
        this.statusMessage = statusMessage;
        repaint();
    }

    public void setProgressColor(Color color) {
        this.progressColor = color;
        repaint();
    }

    public void reset() {
        this.progress = 0.0;
        this.statusMessage = "";
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Background track
        g2.setColor(new Color(30, 41, 59));
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));

        // Border
        g2.setColor(new Color(51, 65, 85));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, h, h));

        // Filled progress
        int fillWidth = (int) (w * progress);
        if (fillWidth > h) {
            GradientPaint gp = new GradientPaint(
                    0, 0, progressColor,
                    fillWidth, 0, new Color(139, 92, 246)
            );
            g2.setPaint(gp);
            g2.fill(new RoundRectangle2D.Float(0, 0, fillWidth, h, h, h));
        }

        // Percentage text or status
        String text = String.format("%d%% %s", (int) (progress * 100), (statusMessage != null ? statusMessage : ""));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(ModernTheme.TEXT_PRIMARY);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        g2.drawString(text, (w - tw) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);

        g2.dispose();
    }
}
