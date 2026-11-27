package netpulse;

import netpulse.client.ClientGUI;
import netpulse.protocol.ProtocolConstants;
import netpulse.server.ServerGUI;
import netpulse.server.SpeedTestServer;
import netpulse.ui.components.ModernButton;
import netpulse.ui.components.ModernCard;
import netpulse.ui.theme.ModernTheme;
import netpulse.util.IconGenerator;
import netpulse.util.NetworkUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Main application launcher and suite hub for NetPulse LAN Speed Tester.
 */
public class NetPulseApp extends JFrame {

    public NetPulseApp() {
        super("NetPulse LAN Speed Tester Suite");
        initUI();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(780, 520);
        setResizable(false);
        setLocationRelativeTo(null);
        getContentPane().setBackground(ModernTheme.BG_DARK);
        setIconImage(ModernTheme.getAppIcon());

        JPanel root = new JPanel(new BorderLayout(20, 20));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        // 1. Top Header Banner
        JPanel header = new JPanel(new BorderLayout(14, 14));
        header.setOpaque(false);

        JLabel logo = new JLabel(new ImageIcon(IconGenerator.createLogo(64)));
        JPanel textBox = new JPanel(new GridLayout(2, 1, 0, 4));
        textBox.setOpaque(false);

        JLabel title = new JLabel("NetPulse LAN Speed Tester");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(ModernTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Academic Project Demonstration Suite  |  Server ↕ Client Gigabit Benchmark");
        subtitle.setFont(ModernTheme.FONT_REGULAR);
        subtitle.setForeground(ModernTheme.TEXT_SECONDARY);

        textBox.add(title);
        textBox.add(subtitle);

        header.add(logo, BorderLayout.WEST);
        header.add(textBox, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // 2. Mode Cards Grid (3 Options)
        JPanel cardsGrid = new JPanel(new GridLayout(1, 3, 16, 0));
        cardsGrid.setOpaque(false);

        cardsGrid.add(createModeCard(
                "Speed Test Client",
                "Connect to a remote LAN server or local server to benchmark Upload, Download, Ping & Jitter with live graphs.",
                "LAUNCH CLIENT",
                ModernTheme.ACCENT_BLUE,
                new Color(37, 99, 235),
                e -> launchClient()
        ));

        cardsGrid.add(createModeCard(
                "Speed Test Server",
                "Start socket server daemon on LAN, detect local IP addresses, and accept multi-threaded benchmark streams.",
                "LAUNCH SERVER",
                ModernTheme.ACCENT_GREEN,
                new Color(5, 150, 105),
                e -> launchServer()
        ));

        cardsGrid.add(createModeCard(
                "Quick Loopback Demo",
                "Starts both the Server and Client simultaneously on 127.0.0.1 for instant single-PC demonstration & review testing.",
                "LAUNCH BOTH",
                ModernTheme.ACCENT_PURPLE,
                new Color(124, 58, 237),
                e -> launchBoth()
        ));

        root.add(cardsGrid, BorderLayout.CENTER);

        // 3. Bottom Information Bar
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        String localIP = NetworkUtils.getPrimaryLANIP();
        JLabel ipLabel = new JLabel("Detected Local LAN IP: " + localIP + "  |  Default Port: " + ProtocolConstants.DEFAULT_PORT);
        ipLabel.setFont(ModernTheme.FONT_SMALL);
        ipLabel.setForeground(ModernTheme.TEXT_MUTED);

        JLabel authorLabel = new JLabel("Individual Project 14: LAN Network Speed Tester");
        authorLabel.setFont(ModernTheme.FONT_SMALL);
        authorLabel.setForeground(ModernTheme.TEXT_MUTED);

        footer.add(ipLabel, BorderLayout.WEST);
        footer.add(authorLabel, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private ModernCard createModeCard(String title, String desc, String btnText, Color btnColor, Color hoverColor, java.awt.event.ActionListener action) {
        ModernCard card = new ModernCard(new BorderLayout(10, 12));
        card.setBorder(new EmptyBorder(18, 16, 18, 16));

        JPanel top = new JPanel(new GridLayout(2, 1, 0, 8));
        top.setOpaque(false);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
        titleLbl.setForeground(ModernTheme.TEXT_PRIMARY);

        JTextArea descArea = new JTextArea(desc);
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setOpaque(false);
        descArea.setFont(ModernTheme.FONT_REGULAR);
        descArea.setForeground(ModernTheme.TEXT_SECONDARY);
        descArea.setFocusable(false);

        top.add(titleLbl);
        top.add(descArea);
        card.add(top, BorderLayout.CENTER);

        ModernButton btn = new ModernButton(btnText, btnColor, hoverColor, btnColor.darker());
        btn.setPreferredSize(new Dimension(160, 42));
        btn.addActionListener(action);
        card.add(btn, BorderLayout.SOUTH);

        return card;
    }

    private void launchClient() {
        ClientGUI clientGUI = new ClientGUI();
        clientGUI.setVisible(true);
    }

    private void launchServer() {
        ServerGUI serverGUI = new ServerGUI();
        serverGUI.setVisible(true);
    }

    private void launchBoth() {
        ServerGUI serverGUI = new ServerGUI();
        serverGUI.setLocation(100, 100);
        serverGUI.setVisible(true);

        ClientGUI clientGUI = new ClientGUI();
        clientGUI.setLocation(940, 100);
        clientGUI.setVisible(true);
    }

    public static void main(String[] args) {
        ModernTheme.setupSystemLookAndFeel();

        if (args.length > 0) {
            String arg = args[0].toLowerCase();
            if (arg.equals("--server") || arg.equals("-s")) {
                SwingUtilities.invokeLater(() -> new ServerGUI().setVisible(true));
                return;
            } else if (arg.equals("--client") || arg.equals("-c")) {
                SwingUtilities.invokeLater(() -> new ClientGUI().setVisible(true));
                return;
            } else if (arg.equals("--both") || arg.equals("-b")) {
                SwingUtilities.invokeLater(() -> {
                    new ServerGUI().setVisible(true);
                    new ClientGUI().setVisible(true);
                });
                return;
            } else if (arg.equals("--cli-server")) {
                int port = ProtocolConstants.DEFAULT_PORT;
                if (args.length > 1) {
                    try { port = Integer.parseInt(args[1]); } catch (Exception ignored) {}
                }
                SpeedTestServer.main(new String[]{String.valueOf(port)});
                return;
            } else if (arg.equals("--help") || arg.equals("-h")) {
                System.out.println("NetPulse LAN Speed Tester v1.0.0");
                System.out.println("Usage:");
                System.out.println("  java -jar NetPulse.jar            (Opens Launcher Suite)");
                System.out.println("  java -jar NetPulse.jar --client   (Opens Client GUI)");
                System.out.println("  java -jar NetPulse.jar --server   (Opens Server GUI)");
                System.out.println("  java -jar NetPulse.jar --both     (Opens both Server and Client)");
                System.out.println("  java -jar NetPulse.jar --cli-server [port] (Headless CLI Server)");
                return;
            }
        }

        SwingUtilities.invokeLater(() -> {
            NetPulseApp app = new NetPulseApp();
            app.setVisible(true);
        });
    }
}
