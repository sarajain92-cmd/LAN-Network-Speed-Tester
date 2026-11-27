package netpulse.server;

import netpulse.protocol.ProtocolConstants;
import netpulse.ui.components.ModernButton;
import netpulse.ui.components.ModernCard;
import netpulse.ui.theme.ModernTheme;
import netpulse.util.FormatUtils;
import netpulse.util.IconGenerator;
import netpulse.util.NetworkUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.List;

/**
 * Modern desktop GUI for the NetPulse LAN Speed Test Server.
 */
public class ServerGUI extends JFrame implements SpeedTestServer.ServerListener {

    private final SpeedTestServer server;
    private JTextField portField;
    private ModernButton toggleServerBtn;
    private JLabel statusBadge;
    private JComboBox<String> ipSelector;
    private JLabel clientCountLabel;
    private JLabel currentActivityLabel;
    private JLabel liveSpeedLabel;
    private JTextArea logArea;

    public ServerGUI() {
        this(ProtocolConstants.DEFAULT_PORT);
    }

    public ServerGUI(int port) {
        super("NetPulse LAN Speed Tester - Server Mode");
        this.server = new SpeedTestServer(port);
        this.server.addListener(this);

        initUI();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(860, 680);
        setMinimumSize(new Dimension(740, 560));
        setLocationRelativeTo(null);
        getContentPane().setBackground(ModernTheme.BG_DARK);
        setIconImage(ModernTheme.getAppIcon());

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        // 1. Header Panel
        root.add(createHeaderPanel(), BorderLayout.NORTH);

        // 2. Center Panel: Controls + Live Stats + IP Details
        JPanel centerPanel = new JPanel(new BorderLayout(14, 14));
        centerPanel.setOpaque(false);

        JPanel topCards = new JPanel(new GridLayout(1, 2, 14, 0));
        topCards.setOpaque(false);
        topCards.add(createControlCard());
        topCards.add(createIpDiscoveryCard());

        centerPanel.add(topCards, BorderLayout.NORTH);

        // Live Activity & Log Card
        JPanel bottomCards = new JPanel(new BorderLayout(12, 12));
        bottomCards.setOpaque(false);
        bottomCards.add(createLiveActivityCard(), BorderLayout.NORTH);
        bottomCards.add(createLogCard(), BorderLayout.CENTER);

        centerPanel.add(bottomCards, BorderLayout.CENTER);
        root.add(centerPanel, BorderLayout.CENTER);

        setContentPane(root);

        // Window closing hook
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (server.isRunning()) {
                    server.stop();
                }
            }
        });
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        // Left brand
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandPanel.setOpaque(false);

        JLabel logoLabel = new JLabel(new ImageIcon(IconGenerator.createLogo(42)));
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("NetPulse Server Engine");
        title.setFont(ModernTheme.FONT_TITLE);
        title.setForeground(ModernTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("High-Throughput LAN Socket Daemon");
        subtitle.setFont(ModernTheme.FONT_SMALL);
        subtitle.setForeground(ModernTheme.TEXT_MUTED);

        titleBox.add(title);
        titleBox.add(subtitle);

        brandPanel.add(logoLabel);
        brandPanel.add(titleBox);

        // Right status badge
        statusBadge = new JLabel("  OFFLINE  ");
        statusBadge.setFont(ModernTheme.FONT_BOLD);
        statusBadge.setOpaque(true);
        statusBadge.setBackground(new Color(239, 68, 68, 40));
        statusBadge.setForeground(ModernTheme.ACCENT_RED);
        statusBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ModernTheme.ACCENT_RED, 1),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));

        header.add(brandPanel, BorderLayout.WEST);
        header.add(statusBadge, BorderLayout.EAST);
        return header;
    }

    private ModernCard createControlCard() {
        ModernCard card = new ModernCard(new BorderLayout(10, 10));

        JLabel title = new JLabel("Server Control & Port");
        title.setFont(ModernTheme.FONT_HEADER);
        title.setForeground(ModernTheme.TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(2, 2, 10, 10));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(8, 0, 8, 0));

        JLabel portLabel = new JLabel("Listen Port:");
        portLabel.setFont(ModernTheme.FONT_REGULAR);
        portLabel.setForeground(ModernTheme.TEXT_SECONDARY);

        portField = new JTextField(String.valueOf(server.getPort()), 6);
        portField.setBackground(ModernTheme.INPUT_BG);
        portField.setForeground(ModernTheme.TEXT_PRIMARY);
        portField.setCaretColor(ModernTheme.TEXT_PRIMARY);
        portField.setFont(ModernTheme.FONT_BOLD);
        portField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ModernTheme.CARD_BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));

        JLabel clientLabel = new JLabel("Active Clients:");
        clientLabel.setFont(ModernTheme.FONT_REGULAR);
        clientLabel.setForeground(ModernTheme.TEXT_SECONDARY);

        clientCountLabel = new JLabel("0 Connected");
        clientCountLabel.setFont(ModernTheme.FONT_BOLD);
        clientCountLabel.setForeground(ModernTheme.ACCENT_CYAN);

        content.add(portLabel);
        content.add(portField);
        content.add(clientLabel);
        content.add(clientCountLabel);

        card.add(content, BorderLayout.CENTER);

        toggleServerBtn = new ModernButton("START SERVER", ModernTheme.ACCENT_GREEN, new Color(5, 150, 105), new Color(4, 120, 87));
        toggleServerBtn.setPreferredSize(new Dimension(140, 38));
        toggleServerBtn.addActionListener(e -> toggleServer());
        card.add(toggleServerBtn, BorderLayout.SOUTH);

        return card;
    }

    private ModernCard createIpDiscoveryCard() {
        ModernCard card = new ModernCard(new BorderLayout(10, 8));

        JLabel title = new JLabel("Server Network IP Addresses");
        title.setFont(ModernTheme.FONT_HEADER);
        title.setForeground(ModernTheme.TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(6, 6));
        center.setOpaque(false);

        JLabel hint = new JLabel("Clients connect using one of these LAN addresses:");
        hint.setFont(ModernTheme.FONT_SMALL);
        hint.setForeground(ModernTheme.TEXT_MUTED);
        center.add(hint, BorderLayout.NORTH);

        ipSelector = new JComboBox<>();
        ipSelector.setBackground(ModernTheme.CARD_BG);
        ipSelector.setForeground(ModernTheme.TEXT_PRIMARY);
        ipSelector.setFont(ModernTheme.FONT_BOLD);
        refreshIPList();
        center.add(ipSelector, BorderLayout.CENTER);

        card.add(center, BorderLayout.CENTER);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnBar.setOpaque(false);

        ModernButton copyBtn = new ModernButton("Copy Selected IP", ModernTheme.ACCENT_BLUE, new Color(37, 99, 235), new Color(29, 78, 216));
        copyBtn.setPreferredSize(new Dimension(140, 36));
        copyBtn.addActionListener(e -> {
            String selected = (String) ipSelector.getSelectedItem();
            if (selected != null) {
                String ipOnly = selected.split(" ")[0];
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(ipOnly), null);
                JOptionPane.showMessageDialog(this, "Copied IP: " + ipOnly, "Clipboard", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        ModernButton refreshBtn = new ModernButton("Refresh", new Color(71, 85, 105), new Color(100, 116, 139), new Color(51, 65, 85));
        refreshBtn.setPreferredSize(new Dimension(90, 36));
        refreshBtn.addActionListener(e -> refreshIPList());

        btnBar.add(copyBtn);
        btnBar.add(refreshBtn);
        card.add(btnBar, BorderLayout.SOUTH);

        return card;
    }

    private ModernCard createLiveActivityCard() {
        ModernCard card = new ModernCard(new GridLayout(1, 2, 16, 8));

        // Left activity text
        JPanel left = new JPanel(new GridLayout(2, 1, 0, 4));
        left.setOpaque(false);
        JLabel actTitle = new JLabel("CURRENT STATUS & CLIENT ACTIVITY");
        actTitle.setFont(new Font("Segoe UI", Font.BOLD, 10));
        actTitle.setForeground(ModernTheme.TEXT_MUTED);

        currentActivityLabel = new JLabel("Server is Idle. Awaiting incoming connections.");
        currentActivityLabel.setFont(ModernTheme.FONT_REGULAR);
        currentActivityLabel.setForeground(ModernTheme.TEXT_PRIMARY);

        left.add(actTitle);
        left.add(currentActivityLabel);

        // Right live throughput meter
        JPanel right = new JPanel(new GridLayout(2, 1, 0, 4));
        right.setOpaque(false);
        JLabel speedTitle = new JLabel("LIVE SERVER WIRE THROUGHPUT");
        speedTitle.setFont(new Font("Segoe UI", Font.BOLD, 10));
        speedTitle.setForeground(ModernTheme.TEXT_MUTED);

        liveSpeedLabel = new JLabel("0.00 Mbps");
        liveSpeedLabel.setFont(ModernTheme.FONT_STAT_DIGITS);
        liveSpeedLabel.setForeground(ModernTheme.ACCENT_CYAN);

        right.add(speedTitle);
        right.add(liveSpeedLabel);

        card.add(left);
        card.add(right);
        return card;
    }

    private ModernCard createLogCard() {
        ModernCard card = new ModernCard(new BorderLayout(8, 8));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Server Connection & Transfer Event Log");
        title.setFont(ModernTheme.FONT_HEADER);
        title.setForeground(ModernTheme.TEXT_PRIMARY);

        ModernButton clearLogBtn = new ModernButton("Clear Log", new Color(51, 65, 85), new Color(71, 85, 105), new Color(30, 41, 59));
        clearLogBtn.setPreferredSize(new Dimension(85, 26));
        clearLogBtn.setFont(ModernTheme.FONT_SMALL);
        clearLogBtn.addActionListener(e -> logArea.setText(""));

        top.add(title, BorderLayout.WEST);
        top.add(clearLogBtn, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(226, 232, 240));
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setMargin(new Insets(8, 8, 8, 8));

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(ModernTheme.CARD_BORDER));
        scroll.getViewport().setBackground(new Color(15, 23, 42));

        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void refreshIPList() {
        ipSelector.removeAllItems();
        List<NetworkUtils.InterfaceInfo> list = NetworkUtils.getLocalIPv4Addresses();
        for (NetworkUtils.InterfaceInfo info : list) {
            ipSelector.addItem(info.getIpAddress() + " - " + info.getDisplayName());
        }
    }

    private void toggleServer() {
        if (!server.isRunning()) {
            try {
                int port = Integer.parseInt(portField.getText().trim());
                if (!NetworkUtils.isValidPort(port)) {
                    JOptionPane.showMessageDialog(this, "Port must be between 1024 and 65535.", "Invalid Port", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                server.setPort(port);
                server.start();
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(this, "Please enter a valid numeric port.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Could not start server:\n" + e.getMessage(), "Server Error", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            server.stop();
        }
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            String ts = FormatUtils.formatDateTime(System.currentTimeMillis()).substring(11);
            logArea.append("[" + ts + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // ServerListener Callbacks
    @Override
    public void onServerStarted(int port, List<NetworkUtils.InterfaceInfo> interfaces) {
        SwingUtilities.invokeLater(() -> {
            statusBadge.setText("  ONLINE - LISTENING  ");
            statusBadge.setBackground(new Color(16, 185, 129, 40));
            statusBadge.setForeground(ModernTheme.ACCENT_GREEN);
            statusBadge.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ModernTheme.ACCENT_GREEN, 1),
                    BorderFactory.createEmptyBorder(6, 14, 6, 14)
            ));

            toggleServerBtn.setText("STOP SERVER");
            toggleServerBtn.setColors(ModernTheme.ACCENT_RED, new Color(220, 38, 38), new Color(185, 28, 28));
            portField.setEnabled(false);

            log("NetPulse Server started listening on port " + port);
            currentActivityLabel.setText("Server Online. Listening for clients on port " + port);
        });
    }

    @Override
    public void onServerStopped() {
        SwingUtilities.invokeLater(() -> {
            statusBadge.setText("  OFFLINE  ");
            statusBadge.setBackground(new Color(239, 68, 68, 40));
            statusBadge.setForeground(ModernTheme.ACCENT_RED);
            statusBadge.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ModernTheme.ACCENT_RED, 1),
                    BorderFactory.createEmptyBorder(6, 14, 6, 14)
            ));

            toggleServerBtn.setText("START SERVER");
            toggleServerBtn.setColors(ModernTheme.ACCENT_GREEN, new Color(5, 150, 105), new Color(4, 120, 87));
            portField.setEnabled(true);
            clientCountLabel.setText("0 Connected");
            currentActivityLabel.setText("Server stopped.");
            liveSpeedLabel.setText("0.00 Mbps");

            log("NetPulse Server stopped.");
        });
    }

    @Override
    public void onClientConnected(String clientAddress) {
        SwingUtilities.invokeLater(() -> {
            clientCountLabel.setText(server.getActiveClientCount() + " Connected");
            currentActivityLabel.setText("Client connected: " + clientAddress);
            log("Client connected from " + clientAddress);
        });
    }

    @Override
    public void onClientDisconnected(String clientAddress) {
        SwingUtilities.invokeLater(() -> {
            clientCountLabel.setText(server.getActiveClientCount() + " Connected");
            currentActivityLabel.setText("Client disconnected: " + clientAddress);
            liveSpeedLabel.setText("0.00 Mbps");
            log("Client disconnected: " + clientAddress);
        });
    }

    @Override
    public void onTransferProgress(String clientAddress, String mode, long bytesTransferred, double speedMbps) {
        SwingUtilities.invokeLater(() -> {
            currentActivityLabel.setText(mode + " active with " + clientAddress + " (" + FormatUtils.formatBytes(bytesTransferred) + ")");
            liveSpeedLabel.setText(FormatUtils.formatMbps(speedMbps));
        });
    }

    @Override
    public void onTransferCompleted(String clientAddress, String mode, long totalBytes, double avgSpeedMbps, long durationMs) {
        SwingUtilities.invokeLater(() -> {
            currentActivityLabel.setText("Completed " + mode + " (" + FormatUtils.formatBytes(totalBytes) + ")");
            liveSpeedLabel.setText("0.00 Mbps");
            log(String.format("Transfer Finished [%s]: %s in %d ms (Average: %.2f Mbps)",
                    mode, FormatUtils.formatBytes(totalBytes), durationMs, avgSpeedMbps));
        });
    }

    @Override
    public void onServerError(String message, Throwable cause) {
        log("ERROR: " + message);
    }

    public static void main(String[] args) {
        ModernTheme.setupSystemLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            ServerGUI gui = new ServerGUI();
            gui.setVisible(true);
        });
    }
}
