package netpulse.ui.components;

import netpulse.ui.theme.ModernTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Modern rounded button with hover and press effects.
 */
public class ModernButton extends JButton {

    private Color normalColor;
    private Color hoverColor;
    private Color pressedColor;
    private Color textColor = Color.WHITE;
    private boolean isHovered = false;
    private boolean isPressed = false;
    private int cornerRadius = 10;

    public ModernButton(String text) {
        this(text, ModernTheme.ACCENT_BLUE, new Color(37, 99, 235), new Color(29, 78, 216));
    }

    public ModernButton(String text, Color normal, Color hover, Color pressed) {
        super(text);
        this.normalColor = normal;
        this.hoverColor = hover;
        this.pressedColor = pressed;

        setFont(ModernTheme.FONT_BOLD);
        setForeground(textColor);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    isHovered = true;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                isPressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    isPressed = true;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                isPressed = false;
                repaint();
            }
        });
    }

    public void setColors(Color normal, Color hover, Color pressed) {
        this.normalColor = normal;
        this.hoverColor = hover;
        this.pressedColor = pressed;
        repaint();
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color bg = normalColor;
        if (!isEnabled()) {
            bg = new Color(51, 65, 85);
            setForeground(new Color(148, 163, 184));
        } else if (isPressed) {
            bg = pressedColor;
            setForeground(textColor);
        } else if (isHovered) {
            bg = hoverColor;
            setForeground(textColor);
        } else {
            setForeground(textColor);
        }

        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, cornerRadius, cornerRadius));

        // Subtle top highlight sheen
        if (isEnabled() && !isPressed) {
            g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 30), 0, h / 2f, new Color(255, 255, 255, 0)));
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h / 2f, cornerRadius, cornerRadius));
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
