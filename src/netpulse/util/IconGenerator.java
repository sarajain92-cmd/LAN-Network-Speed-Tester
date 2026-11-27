package netpulse.util;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility to generate high-resolution application logos and multi-size Windows .ico files.
 */
public class IconGenerator {

    public static BufferedImage createLogo(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();

        // High quality rendering hints
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double s = size / 512.0;

        // 1. Rounded App Icon Container
        int arc = (int) (110 * s);
        int pad = (int) (16 * s);
        int boxSize = size - pad * 2;
        RoundRectangle2D bg = new RoundRectangle2D.Double(pad, pad, boxSize, boxSize, arc, arc);

        // Dark gradient background
        GradientPaint bgGradient = new GradientPaint(
                0, 0, new Color(15, 23, 42),
                size, size, new Color(5, 10, 24)
        );
        g2.setPaint(bgGradient);
        g2.fill(bg);

        // Subtle glowing border
        g2.setStroke(new BasicStroke((float) (5 * s)));
        g2.setPaint(new GradientPaint(
                pad, pad, new Color(0, 242, 254, 180),
                size - pad, size - pad, new Color(79, 70, 229, 120)
        ));
        g2.draw(bg);

        // 2. Circular Speedometer Dial
        double cx = size / 2.0;
        double cy = size / 2.0;
        double r = 160 * s;

        // Background track (semi-circle)
        g2.setStroke(new BasicStroke((float) (22 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(30, 41, 59, 200));
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 210, -240, Arc2D.OPEN));

        // Active speed track gradient (cyan to vibrant purple-blue)
        GradientPaint trackGradient = new GradientPaint(
                (float) (cx - r), (float) (cy + r), new Color(0, 242, 254),
                (float) (cx + r), (float) (cy - r), new Color(99, 102, 241)
        );
        g2.setPaint(trackGradient);
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 210, -185, Arc2D.OPEN));

        // Speedometer tick marks
        g2.setStroke(new BasicStroke((float) (3.5 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i <= 8; i++) {
            double angleDeg = 210 - (i * (240.0 / 8.0));
            double angleRad = Math.toRadians(angleDeg);
            double rInner = 125 * s;
            double rOuter = 142 * s;
            double x1 = cx + rInner * Math.cos(angleRad);
            double y1 = cy - rInner * Math.sin(angleRad);
            double x2 = cx + rOuter * Math.cos(angleRad);
            double y2 = cy - rOuter * Math.sin(angleRad);

            if (i <= 6) {
                g2.setColor(new Color(0, 242, 254, 220));
            } else {
                g2.setColor(new Color(148, 163, 184, 120));
            }
            g2.draw(new Line2D.Double(x1, y1, x2, y2));
        }

        // 3. Central Dynamic Pulse Wave / Speed Arrow
        Path2D pulse = new Path2D.Double();
        pulse.moveTo(cx - 100 * s, cy + 20 * s);
        pulse.lineTo(cx - 45 * s, cy + 20 * s);
        pulse.lineTo(cx - 20 * s, cy - 65 * s);
        pulse.lineTo(cx + 10 * s, cy + 55 * s);
        pulse.lineTo(cx + 35 * s, cy - 25 * s);
        pulse.lineTo(cx + 60 * s, cy + 20 * s);
        pulse.lineTo(cx + 100 * s, cy + 20 * s);

        g2.setStroke(new BasicStroke((float) (10 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setPaint(new GradientPaint(
                (float) (cx - 100 * s), (float) cy, new Color(56, 239, 125),
                (float) (cx + 100 * s), (float) cy, new Color(0, 242, 254)
        ));
        g2.draw(pulse);

        // Glowing center core
        g2.setColor(new Color(255, 255, 255, 220));
        g2.fill(new Ellipse2D.Double(cx + 35 * s - 7 * s, cy - 25 * s - 7 * s, 14 * s, 14 * s));

        // 4. LAN Node Indicators (Small network link dots)
        g2.setColor(new Color(56, 239, 125));
        g2.fill(new Ellipse2D.Double(cx - 75 * s, cy + 120 * s, 18 * s, 18 * s));
        g2.setColor(new Color(0, 242, 254));
        g2.fill(new Ellipse2D.Double(cx + 75 * s, cy + 120 * s, 18 * s, 18 * s));

        // LAN Link line
        g2.setStroke(new BasicStroke((float) (3 * s), BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{8 * (float)s, 6 * (float)s}, 0));
        g2.setColor(new Color(148, 163, 184, 180));
        g2.draw(new Line2D.Double(cx - 60 * s, cy + 129 * s, cx + 60 * s, cy + 129 * s));

        // Center LAN icon/text label "NETPULSE"
        if (size >= 128) {
            g2.setFont(new Font("Segoe UI", Font.BOLD, (int) (22 * s)));
            g2.setColor(new Color(226, 232, 240));
            FontMetrics fm = g2.getFontMetrics();
            String label = "NETPULSE";
            int tw = fm.stringWidth(label);
            g2.drawString(label, (int) (cx - tw / 2.0), (int) (cy + 175 * s));
        }

        g2.dispose();
        return image;
    }

    /**
     * Writes an ICO file containing PNG streams for the provided dimensions.
     */
    public static void writeIcoFile(File icoFile, int[] dimensions) throws IOException {
        List<byte[]> pngBytesList = new ArrayList<>();
        for (int dim : dimensions) {
            BufferedImage img = createLogo(dim);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", baos);
            pngBytesList.add(baos.toByteArray());
        }

        int count = dimensions.length;
        int headerSize = 6 + count * 16;
        int currentOffset = headerSize;

        ByteBuffer buffer = ByteBuffer.allocate(headerSize + pngBytesList.stream().mapToInt(b -> b.length).sum());
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        // ICO Header
        buffer.putShort((short) 0); // Reserved
        buffer.putShort((short) 1); // 1 = ICO
        buffer.putShort((short) count); // Image count

        // Directory entries
        for (int i = 0; i < count; i++) {
            int dim = dimensions[i];
            byte[] data = pngBytesList.get(i);
            buffer.put((byte) (dim >= 256 ? 0 : dim)); // Width
            buffer.put((byte) (dim >= 256 ? 0 : dim)); // Height
            buffer.put((byte) 0); // Colors
            buffer.put((byte) 0); // Reserved
            buffer.putShort((short) 1); // Color planes
            buffer.putShort((short) 32); // Bits per pixel
            buffer.putInt(data.length); // Size of image data
            buffer.putInt(currentOffset); // Offset of image data
            currentOffset += data.length;
        }

        // Image data
        for (byte[] data : pngBytesList) {
            buffer.put(data);
        }

        try (FileOutputStream fos = new FileOutputStream(icoFile)) {
            fos.write(buffer.array());
        }
    }

    public static void main(String[] args) {
        try {
            File resDir = new File("resources");
            if (!resDir.exists()) {
                resDir.mkdirs();
            }

            File pngFile = new File(resDir, "icon.png");
            File icoFile = new File(resDir, "icon.ico");

            BufferedImage logo512 = createLogo(512);
            ImageIO.write(logo512, "PNG", pngFile);
            System.out.println("Generated PNG icon: " + pngFile.getAbsolutePath());

            int[] sizes = {16, 32, 48, 64, 128, 256};
            writeIcoFile(icoFile, sizes);
            System.out.println("Generated Multi-Size Windows ICO icon: " + icoFile.getAbsolutePath());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
