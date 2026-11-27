package netpulse.ui.components;

import netpulse.ui.theme.ModernTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Metric summary badge displaying title, primary value, unit, and subtitle.
 */
public class StatBadge extends JPanel {

    private final String title;
    private String value;
    private String unit;
    private String subtitle;
    private Color accentColor;

    public StatBadge(String title, String initialValue, String unit, Color accent) {
        this.title = title;
        this.value = initialValue;
        this.unit = unit;
        this.subtitle = "";
        this.accentColor = accent;

        setOpaque(false);
        setPreferredSize(new Dimension(145, 95));
        setMinimumSize(new Dimension(120, 85));
    }

    public void update(String value, String unit, String subtitle) {
        this.value = value;
        this.unit = unit;
        this.subtitle = subtitle;
        repaint();
    }

    public void setAccentColor(Color color) {
        this.accentColor = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Background
        g2.setColor(new Color(24, 33, 49));
        g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 10, 10));

        // Border
        g2.setColor(new Color(51, 65, 85, 120));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 10, 10));

        // Top Accent indicator bar
        g2.setColor(accentColor);
        g2.fill(new RoundRectangle2D.Float(12, 0, 28, 3, 2, 2));

        // Title
        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g2.setColor(ModernTheme.TEXT_MUTED);
        g2.drawString(title.toUpperCase(), 14, 20);

        // Value
        g2.setFont(new Font("Segoe UI", Font.BOLD, 19));
        g2.setColor(ModernTheme.TEXT_PRIMARY);
        g2.drawString(value, 14, 48);

        // Unit
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(accentColor);
        FontMetrics fmV = g2.getFontMetrics(new Font("Segoe UI", Font.BOLD, 19));
        int valW = fmV.stringWidth(value);
        g2.drawString(unit, 18 + valW, 46);

        // Subtitle
        if (subtitle != null && !subtitle.isEmpty()) {
            g2.setFont(ModernTheme.FONT_SMALL);
            g2.setColor(ModernTheme.TEXT_SECONDARY);
            g2.drawString(subtitle, 14, 72);
        }

        g2.dispose();
    }
}
