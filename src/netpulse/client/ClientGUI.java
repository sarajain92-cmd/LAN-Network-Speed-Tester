package netpulse.client;

import netpulse.history.HistoryManager;
import netpulse.model.SpeedSample;
import netpulse.protocol.ProtocolConstants;
import netpulse.protocol.SpeedTestResult;
import netpulse.protocol.TestType;
import netpulse.server.SpeedTestServer;
import netpulse.ui.components.*;
import netpulse.ui.theme.ModernTheme;
import netpulse.ui.util.ReportExporter;
import netpulse.util.FormatUtils;
import netpulse.util.IconGenerator;
import netpulse.util.NetworkUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/**
 * Modern desktop GUI for the NetPulse LAN Speed Test Client.
 */
public class ClientGUI extends JFrame implements SpeedTestClient.SpeedTestListener {

    private final TestConfig config = new TestConfig();
    private final HistoryManager historyManager = new HistoryManager();
    private SpeedTestClient client;

    // UI Controls
    private JTextField hostField;
    private JTextField portField;
    private JComboBox<String> sizeCombo;
    private JComboBox<TestType> testTypeCombo;
    private JComboBox<String> unitCombo;
    private ModernButton startBtn;
    private ModernButton cancelBtn;
    private ModernButton historyBtn;
    private ModernButton exportReportBtn;
    private ModernButton localServerBtn;

    // Dynamic Visualizers
    private SpeedGauge speedGauge;
    private RealtimeGraph realtimeGraph;
    private ModernProgressBar progressBar;

    // Metric Badges
    private StatBadge downloadBadge;
    private StatBadge uploadBadge;
    private StatBadge pingBadge;
    private StatBadge jitterBadge;

    // Last completed result for export
    private SpeedTestResult lastCompletedResult = null;

    // Optional embedded server for 1-click single-PC demonstration
    private SpeedTestServer embeddedServer = null;

    public ClientGUI() {
        super("NetPulse LAN Speed Tester - Client Mode");
        initUI();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1080, 780);
        setMinimumSize(new Dimension(940, 680));
        setLocationRelativeTo(null);
        getContentPane().setBackground(ModernTheme.BG_DARK);
        setIconImage(ModernTheme.getAppIcon());

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        // 1. Header
        root.add(createHeaderPanel(), BorderLayout.NORTH);

        // 2. Center visualizer (Gauge + Graph + Stat Badges)
        root.add(createVisualizerPanel(), BorderLayout.CENTER);

        // 3. Bottom controls and config card
        root.add(createBottomControlsPanel(), BorderLayout.SOUTH);

        setContentPane(root);

        // Window closing hook
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (client != null) {
                    client.cancel();
                }
                if (embeddedServer != null && embeddedServer.isRunning()) {
                    embeddedServer.stop();
                }
            }
        });
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        // Left brand
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        JLabel logo = new JLabel(new ImageIcon(IconGenerator.createLogo(42)));
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("NetPulse LAN Speed Tester");
        title.setFont(ModernTheme.FONT_TITLE);
        title.setForeground(ModernTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("High-Speed Local Area Network Bandwidth & Latency Benchmark");
        subtitle.setFont(ModernTheme.FONT_SMALL);
        subtitle.setForeground(ModernTheme.TEXT_MUTED);

        titleBox.add(title);
        titleBox.add(subtitle);

        brand.add(logo);
        brand.add(titleBox);

        // Right actions
        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        topActions.setOpaque(false);

        localServerBtn = new ModernButton("Start Local Server", new Color(71, 85, 105), new Color(100, 116, 139), new Color(51, 65, 85));
        localServerBtn.setPreferredSize(new Dimension(145, 36));
        localServerBtn.addActionListener(e -> toggleEmbeddedServer());

        historyBtn = new ModernButton("View History", ModernTheme.ACCENT_PURPLE, new Color(124, 58, 237), new Color(109, 40, 217));
        historyBtn.setPreferredSize(new Dimension(120, 36));
        historyBtn.addActionListener(e -> openHistoryDialog());

        exportReportBtn = new ModernButton("Export Report", ModernTheme.ACCENT_GREEN, new Color(5, 150, 105), new Color(4, 120, 87));
        exportReportBtn.setPreferredSize(new Dimension(130, 36));
        exportReportBtn.setEnabled(false);
        exportReportBtn.addActionListener(e -> exportReport());

        topActions.add(localServerBtn);
        topActions.add(historyBtn);
        topActions.add(exportReportBtn);

        header.add(brand, BorderLayout.WEST);
        header.add(topActions, BorderLayout.EAST);
        return header;
    }

    private JPanel createVisualizerPanel() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setOpaque(false);

        // Center Split: Gauge (left) + Realtime Graph (right)
        JPanel mainViz = new JPanel(new GridLayout(1, 2, 14, 0));
        mainViz.setOpaque(false);

        // Left Gauge Card
        ModernCard gaugeCard = new ModernCard(new BorderLayout(8, 8));
        JLabel gaugeTitle = new JLabel("LIVE NETWORK SPEEDOMETER");
        gaugeTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        gaugeTitle.setForeground(ModernTheme.TEXT_MUTED);
        gaugeCard.add(gaugeTitle, BorderLayout.NORTH);

        speedGauge = new SpeedGauge();
        gaugeCard.add(speedGauge, BorderLayout.CENTER);
        mainViz.add(gaugeCard);

        // Right Graph Card
        ModernCard graphCard = new ModernCard(new BorderLayout(8, 8));
        JLabel graphTitle = new JLabel("REAL-TIME BANDWIDTH TRANSFER CURVE");
        graphTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        graphTitle.setForeground(ModernTheme.TEXT_MUTED);
        graphCard.add(graphTitle, BorderLayout.NORTH);

        realtimeGraph = new RealtimeGraph();
        graphCard.add(realtimeGraph, BorderLayout.CENTER);
        mainViz.add(graphCard);

        panel.add(mainViz, BorderLayout.CENTER);

        // Stat Badges row (4 columns) + Progress Bar
        JPanel statContainer = new JPanel(new BorderLayout(10, 10));
        statContainer.setOpaque(false);

        JPanel badgesRow = new JPanel(new GridLayout(1, 4, 12, 0));
        badgesRow.setOpaque(false);

        downloadBadge = new StatBadge("Download", "--", "Mbps", ModernTheme.ACCENT_CYAN);
        uploadBadge = new StatBadge("Upload", "--", "Mbps", ModernTheme.ACCENT_GREEN);
        pingBadge = new StatBadge("Latency (Ping)", "--", "ms", ModernTheme.ACCENT_AMBER);
        jitterBadge = new StatBadge("Jitter", "--", "ms", ModernTheme.ACCENT_PURPLE);

        badgesRow.add(downloadBadge);
        badgesRow.add(uploadBadge);
        badgesRow.add(pingBadge);
        badgesRow.add(jitterBadge);

        statContainer.add(badgesRow, BorderLayout.NORTH);

        // Progress bar
        progressBar = new ModernProgressBar();
        statContainer.add(progressBar, BorderLayout.SOUTH);

        panel.add(statContainer, BorderLayout.SOUTH);
        return panel;
    }

    private ModernCard createBottomControlsPanel() {
        ModernCard card = new ModernCard(new BorderLayout(12, 12));

        // Form Row 1: Server Target + Test Settings
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 1: Labels
        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.25; form.add(createFieldLabel("Server IP / Hostname:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.12; form.add(createFieldLabel("Port:"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.22; form.add(createFieldLabel("Test Benchmark Mode:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.20; form.add(createFieldLabel("Data Payload Size:"), gbc);
        gbc.gridx = 4; gbc.weightx = 0.15; form.add(createFieldLabel("Speed Units:"), gbc);

        // Row 2: Inputs
        gbc.gridy = 1;

        // Host
        gbc.gridx = 0;
        hostField = new JTextField("127.0.0.1", 12);
        styleTextField(hostField);
        form.add(hostField, gbc);

        // Port
        gbc.gridx = 1;
        portField = new JTextField(String.valueOf(ProtocolConstants.DEFAULT_PORT), 5);
        styleTextField(portField);
        form.add(portField, gbc);

        // Test Type
        gbc.gridx = 2;
        testTypeCombo = new JComboBox<>(TestType.values());
        testTypeCombo.setSelectedItem(TestType.FULL);
        styleComboBox(testTypeCombo);
        form.add(testTypeCombo, gbc);

        // Data Size
        gbc.gridx = 3;
        String[] sizePresets = {"10 MB", "50 MB", "100 MB", "250 MB", "500 MB", "1000 MB (1 GB)", "Custom Size..."};
        sizeCombo = new JComboBox<>(sizePresets);
        sizeCombo.setSelectedIndex(2); // 100 MB
        styleComboBox(sizeCombo);
        sizeCombo.addActionListener(e -> handleSizeSelection());
        form.add(sizeCombo, gbc);

        // Units
        gbc.gridx = 4;
        String[] units = {"Mbps (Megabits)", "MB/s (Megabytes)"};
        unitCombo = new JComboBox<>(units);
        unitCombo.setSelectedIndex(0);
        styleComboBox(unitCombo);
        unitCombo.addActionListener(e -> {
            boolean isMBps = unitCombo.getSelectedIndex() == 1;
            realtimeGraph.setUnit(isMBps);
            speedGauge.setSpeed(0, isMBps ? "MB/s" : "Mbps");
        });
        form.add(unitCombo, gbc);

        card.add(form, BorderLayout.CENTER);

        // Action Buttons Row (START / CANCEL)
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4));
        actionRow.setOpaque(false);

        startBtn = new ModernButton("  START SPEED TEST  ", ModernTheme.ACCENT_BLUE, new Color(37, 99, 235), new Color(29, 78, 216));
        startBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        startBtn.setPreferredSize(new Dimension(240, 44));
        startBtn.addActionListener(e -> startSpeedTest());

        cancelBtn = new ModernButton("CANCEL", ModernTheme.ACCENT_RED, new Color(220, 38, 38), new Color(185, 28, 28));
        cancelBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        cancelBtn.setPreferredSize(new Dimension(130, 44));
        cancelBtn.setEnabled(false);
        cancelBtn.addActionListener(e -> cancelSpeedTest());

        actionRow.add(startBtn);
        actionRow.add(cancelBtn);

        card.add(actionRow, BorderLayout.SOUTH);
        return card;
    }

    private JLabel createFieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ModernTheme.FONT_SMALL);
        l.setForeground(ModernTheme.TEXT_SECONDARY);
        return l;
    }

    private void styleTextField(JTextField tf) {
        tf.setBackground(ModernTheme.INPUT_BG);
        tf.setForeground(ModernTheme.TEXT_PRIMARY);
        tf.setCaretColor(ModernTheme.TEXT_PRIMARY);
        tf.setFont(ModernTheme.FONT_BOLD);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ModernTheme.CARD_BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    private void styleComboBox(JComboBox<?> cb) {
        cb.setBackground(ModernTheme.CARD_BG);
        cb.setForeground(ModernTheme.TEXT_PRIMARY);
        cb.setFont(ModernTheme.FONT_REGULAR);
    }

    private void handleSizeSelection() {
        int idx = sizeCombo.getSelectedIndex();
        if (idx == 6) { // Custom
            String input = JOptionPane.showInputDialog(this,
                    "Enter custom transfer data size in Megabytes (MB):", "150");
            if (input != null && !input.trim().isEmpty()) {
                try {
                    long mb = Long.parseLong(input.trim());
                    if (mb <= 0 || mb > 10000) {
                        JOptionPane.showMessageDialog(this, "Size must be between 1 MB and 10,000 MB.", "Invalid Size", JOptionPane.ERROR_MESSAGE);
                        sizeCombo.setSelectedIndex(2);
                    } else {
                        config.setDataSizeBytes(mb * 1024L * 1024L);
                    }
                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(this, "Invalid number.", "Error", JOptionPane.ERROR_MESSAGE);
                    sizeCombo.setSelectedIndex(2);
                }
            } else {
                sizeCombo.setSelectedIndex(2);
            }
        } else {
            long[] sizes = {10, 50, 100, 250, 500, 1000};
            config.setDataSizeBytes(sizes[idx] * 1024L * 1024L);
        }
    }

    private void startSpeedTest() {
        String host = hostField.getText().trim();
        if (!NetworkUtils.isValidHost(host)) {
            JOptionPane.showMessageDialog(this, "Please enter a valid Server IP or hostname.", "Invalid Host", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (!NetworkUtils.isValidPort(port)) throw new NumberFormatException();
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Please enter a valid port between 1024 and 65535.", "Invalid Port", JOptionPane.ERROR_MESSAGE);
            return;
        }

        config.setServerHost(host);
        config.setServerPort(port);
        config.setTestType((TestType) testTypeCombo.getSelectedItem());
        config.setUnit(unitCombo.getSelectedIndex() == 1 ? TestConfig.SpeedUnit.MB_PER_SEC : TestConfig.SpeedUnit.MBPS);

        // Reset visualizers
        speedGauge.reset();
        realtimeGraph.clear();
        progressBar.reset();
        exportReportBtn.setEnabled(false);

        // UI state toggle
        startBtn.setEnabled(false);
        cancelBtn.setEnabled(true);
        hostField.setEnabled(false);
        portField.setEnabled(false);
        sizeCombo.setEnabled(false);
        testTypeCombo.setEnabled(false);

        client = new SpeedTestClient(config);
        client.addListener(this);
        client.startAsync();
    }

    private void cancelSpeedTest() {
        if (client != null) {
            client.cancel();
        }
    }

    private void resetUIControls() {
        startBtn.setEnabled(true);
        cancelBtn.setEnabled(false);
        hostField.setEnabled(true);
        portField.setEnabled(true);
        sizeCombo.setEnabled(true);
        testTypeCombo.setEnabled(true);
    }

    private void toggleEmbeddedServer() {
        if (embeddedServer == null || !embeddedServer.isRunning()) {
            try {
                int port = Integer.parseInt(portField.getText().trim());
                embeddedServer = new SpeedTestServer(port);
                embeddedServer.start();
                localServerBtn.setText("Stop Local Server");
                localServerBtn.setColors(ModernTheme.ACCENT_RED, new Color(220, 38, 38), new Color(185, 28, 28));
                hostField.setText("127.0.0.1");
                JOptionPane.showMessageDialog(this,
                        "Local NetPulse Server started on port " + port + "!\nYou can now run benchmark tests directly to 127.0.0.1.",
                        "Local Server Started", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to start local server:\n" + ex.getMessage(), "Server Error", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            embeddedServer.stop();
            localServerBtn.setText("Start Local Server");
            localServerBtn.setColors(new Color(71, 85, 105), new Color(100, 116, 139), new Color(51, 65, 85));
            JOptionPane.showMessageDialog(this, "Local server stopped.", "Server Stopped", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void openHistoryDialog() {
        HistoryDialog dlg = new HistoryDialog(this, historyManager);
        dlg.setVisible(true);
    }

    private void exportReport() {
        if (lastCompletedResult == null) {
            JOptionPane.showMessageDialog(this, "No completed test result to export.", "Notice", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] options = {"Export as Image Certificate (PNG)", "Export as Text Summary", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this,
                "Select export format for this benchmark report:",
                "Export Benchmark Report",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        if (choice == 0) {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File("NetPulse_Report_" + System.currentTimeMillis() + ".png"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    ReportExporter.exportReportImage(lastCompletedResult, fc.getSelectedFile());
                    JOptionPane.showMessageDialog(this, "Report Certificate saved to:\n" + fc.getSelectedFile().getAbsolutePath(),
                            "Report Exported", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this, "Failed to save image: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else if (choice == 1) {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File("NetPulse_Report_" + System.currentTimeMillis() + ".txt"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    ReportExporter.exportReportText(lastCompletedResult, fc.getSelectedFile());
                    JOptionPane.showMessageDialog(this, "Text report saved to:\n" + fc.getSelectedFile().getAbsolutePath(),
                            "Report Exported", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this, "Failed to save text report: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    // SpeedTestListener Callbacks
    @Override
    public void onTestStarted(TestType type) {
        SwingUtilities.invokeLater(() -> {
            speedGauge.setStatusText("INITIALIZING...");
            progressBar.setProgress(0.0, "Starting " + type.getDisplayName() + "...");
        });
    }

    @Override
    public void onPingUpdate(int seq, int total, double currentPingMs, double avgPingMs, double jitterMs) {
        SwingUtilities.invokeLater(() -> {
            speedGauge.setStatusText("TESTING PING (" + seq + "/" + total + ")");
            speedGauge.setSpeed(currentPingMs, "ms");
            speedGauge.setArcColor(ModernTheme.ACCENT_AMBER);

            pingBadge.update(String.format("%.1f", currentPingMs), "ms", "Avg: " + String.format("%.1f", avgPingMs));
            jitterBadge.update(String.format("%.1f", jitterMs), "ms", "Packets: " + seq + "/" + total);

            double progress = (double) seq / total;
            progressBar.setProgress(progress, String.format("Ping %d of %d (%.1f ms)", seq, total, currentPingMs));
        });
    }

    @Override
    public void onTransferProgress(TestType stage, SpeedSample sample) {
        SwingUtilities.invokeLater(() -> {
            boolean isMBps = unitCombo.getSelectedIndex() == 1;
            double displaySpeed = isMBps ? sample.getInstantSpeedMBps() : sample.getInstantSpeedMbps();
            String unitStr = isMBps ? "MB/s" : "Mbps";

            if (stage == TestType.DOWNLOAD) {
                speedGauge.setArcColor(ModernTheme.ACCENT_CYAN);
                speedGauge.setStatusText("DOWNLOADING...");
                realtimeGraph.setChartColor(ModernTheme.ACCENT_CYAN, new Color(0, 242, 254, 40));
                downloadBadge.update(String.format("%.2f", displaySpeed), unitStr, "Avg: " + String.format("%.2f", isMBps ? sample.getAverageSpeedMBps() : sample.getAverageSpeedMbps()));
            } else if (stage == TestType.UPLOAD) {
                speedGauge.setArcColor(ModernTheme.ACCENT_GREEN);
                speedGauge.setStatusText("UPLOADING...");
                realtimeGraph.setChartColor(ModernTheme.ACCENT_GREEN, new Color(16, 185, 129, 40));
                uploadBadge.update(String.format("%.2f", displaySpeed), unitStr, "Avg: " + String.format("%.2f", isMBps ? sample.getAverageSpeedMBps() : sample.getAverageSpeedMbps()));
            }

            speedGauge.setSpeed(displaySpeed, unitStr);
            realtimeGraph.addSample(sample);

            String progressText = String.format("%s: %s / %s",
                    stage.getDisplayName(),
                    FormatUtils.formatBytes(sample.getBytesSoFar()),
                    FormatUtils.formatBytes(config.getDataSizeBytes()));
            progressBar.setProgress(sample.getProgressFraction(), progressText);
        });
    }

    @Override
    public void onStageCompleted(TestType stage, SpeedTestResult stageResult) {
        SwingUtilities.invokeLater(() -> {
            boolean isMBps = unitCombo.getSelectedIndex() == 1;
            String unitStr = isMBps ? "MB/s" : "Mbps";

            if (stage == TestType.PING) {
                pingBadge.update(String.format("%.1f", stageResult.getPingMs()), "ms", "Min: " + String.format("%.1f", stageResult.getPingMs()));
                jitterBadge.update(String.format("%.1f", stageResult.getJitterMs()), "ms", "Jitter (RTT diff)");
            } else if (stage == TestType.DOWNLOAD) {
                double avg = isMBps ? stageResult.getAverageSpeedMBps() : stageResult.getAverageSpeedMbps();
                double peak = isMBps ? stageResult.getPeakSpeedMBps() : stageResult.getPeakSpeedMbps();
                downloadBadge.update(String.format("%.2f", avg), unitStr, "Peak: " + String.format("%.2f", peak) + " " + unitStr);
            } else if (stage == TestType.UPLOAD) {
                double avg = isMBps ? stageResult.getAverageSpeedMBps() : stageResult.getAverageSpeedMbps();
                double peak = isMBps ? stageResult.getPeakSpeedMBps() : stageResult.getPeakSpeedMbps();
                uploadBadge.update(String.format("%.2f", avg), unitStr, "Peak: " + String.format("%.2f", peak) + " " + unitStr);
            }
        });
    }

    @Override
    public void onTestCompleted(SpeedTestResult finalResult) {
        SwingUtilities.invokeLater(() -> {
            this.lastCompletedResult = finalResult;
            historyManager.addRecord(finalResult, "Success");

            speedGauge.setStatusText("COMPLETED");
            progressBar.setProgress(1.0, "Benchmark Completed Successfully!");
            exportReportBtn.setEnabled(true);
            resetUIControls();

            // Pop up a friendly completion summary
            String msg = String.format(
                    "Benchmark Finished!\n\n" +
                    "Test Type:         %s\n" +
                    "Server:            %s:%d\n" +
                    "Average Speed:     %s\n" +
                    "Peak Speed:        %s\n" +
                    "Data Transferred:  %s\n" +
                    "Duration:          %s\n" +
                    "Ping Latency:      %s\n" +
                    "Jitter:            %s\n\n" +
                    "Results saved to History. Click 'Export Report' to save certificate.",
                    finalResult.getTestType().getDisplayName(),
                    finalResult.getServerAddress(), finalResult.getServerPort(),
                    FormatUtils.formatMbps(finalResult.getAverageSpeedMbps()),
                    FormatUtils.formatMbps(finalResult.getPeakSpeedMbps()),
                    FormatUtils.formatBytes(finalResult.getTotalBytes()),
                    FormatUtils.formatDuration(finalResult.getDurationMillis()),
                    FormatUtils.formatLatency(finalResult.getPingMs()),
                    FormatUtils.formatLatency(finalResult.getJitterMs())
            );

            JOptionPane.showMessageDialog(this, msg, "Benchmark Complete", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    @Override
    public void onError(String message, Throwable cause) {
        SwingUtilities.invokeLater(() -> {
            speedGauge.setStatusText("ERROR");
            progressBar.setProgress(0.0, "Test Failed: " + message);
            resetUIControls();

            JOptionPane.showMessageDialog(this, message, "Connection / Test Error", JOptionPane.ERROR_MESSAGE);
        });
    }

    @Override
    public void onCancelled() {
        SwingUtilities.invokeLater(() -> {
            speedGauge.setStatusText("CANCELLED");
            speedGauge.setSpeed(0, "Mbps");
            progressBar.setProgress(0.0, "Test cancelled by user.");
            resetUIControls();
        });
    }

    public static void main(String[] args) {
        ModernTheme.setupSystemLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            ClientGUI gui = new ClientGUI();
            gui.setVisible(true);
        });
    }
}
