package netpulse.ui.theme;

import javax.swing.*;
import java.awt.*;

/**
 * Modern dark-mode palette, typography, and styling helpers for NetPulse.
 */
public class ModernTheme {

    // Backgrounds
    public static final Color BG_DARK = new Color(15, 23, 42);       // #0F172A (Deep Slate)
    public static final Color CARD_BG = new Color(30, 41, 59);       // #1E293B (Card Slate)
    public static final Color CARD_BG_HOVER = new Color(39, 53, 76);
    public static final Color CARD_BORDER = new Color(51, 65, 85);   // #334155
    public static final Color INPUT_BG = new Color(15, 23, 42);

    // Accents
    public static final Color ACCENT_CYAN = new Color(0, 242, 254);     // #00F2FE
    public static final Color ACCENT_BLUE = new Color(13, 110, 253);    // #0D6EFD
    public static final Color ACCENT_GREEN = new Color(16, 185, 129);   // #10B981 (Emerald)
    public static final Color ACCENT_AMBER = new Color(245, 158, 11);   // #F59E0B (Amber)
    public static final Color ACCENT_PURPLE = new Color(139, 92, 246);  // #8B5CF6
    public static final Color ACCENT_RED = new Color(239, 68, 68);      // #EF4444 (Rose)

    // Text Colors
    public static final Color TEXT_PRIMARY = new Color(248, 250, 252);   // #F8FAFC
    public static final Color TEXT_SECONDARY = new Color(148, 163, 184); // #94A3B8
    public static final Color TEXT_MUTED = new Color(100, 116, 139);     // #64748B

    // Typography
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_HERO_DIGITS = new Font("Segoe UI", Font.BOLD, 46);
    public static final Font FONT_STAT_DIGITS = new Font("Segoe UI", Font.BOLD, 22);

    public static void setupSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
    }

    public static Image getAppIcon() {
        try {
            // Try loading from resources file or classpath
            java.io.File iconFile = new java.io.File("resources/icon.png");
            if (iconFile.exists()) {
                return javax.imageio.ImageIO.read(iconFile);
            }
            java.io.InputStream is = ModernTheme.class.getResourceAsStream("/icon.png");
            if (is != null) {
                return javax.imageio.ImageIO.read(is);
            }
        } catch (Exception ignored) {}
        // Fallback dynamically generated
        return netpulse.util.IconGenerator.createLogo(128);
    }
}
