package netpulse.ui.components;

import netpulse.history.HistoryManager;
import netpulse.model.HistoryRecord;
import netpulse.ui.theme.ModernTheme;
import netpulse.util.FormatUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.File;
import java.util.List;

/**
 * Modern modal dialog for viewing, filtering, and exporting benchmark test history.
 */
public class HistoryDialog extends JDialog {

    private final HistoryManager historyManager;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private final JLabel summaryLabel;

    public HistoryDialog(Frame parent, HistoryManager historyManager) {
        super(parent, "NetPulse - Test History & Benchmarks", true);
        this.historyManager = historyManager;

        setSize(920, 520);
        setLocationRelativeTo(parent);
        getContentPane().setBackground(ModernTheme.BG_DARK);
        setLayout(new BorderLayout(12, 12));

        // 1. Top Bar: Title & Search
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setOpaque(false);
        topPanel.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));

        JLabel titleLabel = new JLabel("Test History Log");
        titleLabel.setFont(ModernTheme.FONT_TITLE);
        titleLabel.setForeground(ModernTheme.TEXT_PRIMARY);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        JLabel searchIcon = new JLabel("Search / Filter:");
        searchIcon.setFont(ModernTheme.FONT_REGULAR);
        searchIcon.setForeground(ModernTheme.TEXT_SECONDARY);

        searchField = new JTextField(16);
        searchField.setBackground(ModernTheme.CARD_BG);
        searchField.setForeground(ModernTheme.TEXT_PRIMARY);
        searchField.setCaretColor(ModernTheme.TEXT_PRIMARY);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ModernTheme.CARD_BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));

        searchPanel.add(searchIcon);
        searchPanel.add(searchField);

        topPanel.add(titleLabel, BorderLayout.WEST);
        topPanel.add(searchPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // 2. Table Setup
        String[] columnNames = {
                "Test ID", "Date Time", "Type", "Server", "Data Size", "Duration", "Avg Speed", "Peak Speed", "Ping", "Status"
        };
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);

        // Table Styling
        table.setBackground(ModernTheme.CARD_BG);
        table.setForeground(ModernTheme.TEXT_PRIMARY);
        table.setGridColor(new Color(51, 65, 85, 100));
        table.setRowHeight(30);
        table.setFont(ModernTheme.FONT_REGULAR);
        table.setSelectionBackground(new Color(13, 110, 253, 120));
        table.setSelectionForeground(Color.WHITE);

        // Header Styling
        table.getTableHeader().setBackground(new Color(24, 33, 49));
        table.getTableHeader().setForeground(ModernTheme.TEXT_SECONDARY);
        table.getTableHeader().setFont(ModernTheme.FONT_BOLD);
        table.getTableHeader().setBorder(BorderFactory.createLineBorder(ModernTheme.CARD_BORDER));

        // Center align columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        centerRenderer.setOpaque(false);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(ModernTheme.CARD_BG);
        scrollPane.setBorder(BorderFactory.createLineBorder(ModernTheme.CARD_BORDER));
        scrollPane.setOpaque(false);

        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setOpaque(false);
        tableContainer.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        tableContainer.add(scrollPane, BorderLayout.CENTER);
        add(tableContainer, BorderLayout.CENTER);

        // 3. Bottom Bar: Summary & Buttons
        JPanel bottomPanel = new JPanel(new BorderLayout(12, 12));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(12, 20, 16, 20));

        summaryLabel = new JLabel();
        summaryLabel.setFont(ModernTheme.FONT_REGULAR);
        summaryLabel.setForeground(ModernTheme.TEXT_SECONDARY);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setOpaque(false);

        ModernButton exportBtn = new ModernButton("Export CSV", ModernTheme.ACCENT_GREEN, new Color(5, 150, 105), new Color(4, 120, 87));
        ModernButton clearBtn = new ModernButton("Clear History", ModernTheme.ACCENT_RED, new Color(220, 38, 38), new Color(185, 28, 28));
        ModernButton closeBtn = new ModernButton("Close", new Color(71, 85, 105), new Color(100, 116, 139), new Color(51, 65, 85));

        btnPanel.add(exportBtn);
        btnPanel.add(clearBtn);
        btnPanel.add(closeBtn);

        bottomPanel.add(summaryLabel, BorderLayout.WEST);
        bottomPanel.add(btnPanel, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // Listeners
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            private void filter() {
                String text = searchField.getText().trim();
                if (text.isEmpty()) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text));
                }
            }
        });

        exportBtn.addActionListener(e -> exportCsv());
        clearBtn.addActionListener(e -> clearHistory());
        closeBtn.addActionListener(e -> dispose());

        loadTableData();
    }

    private void loadTableData() {
        tableModel.setRowCount(0);
        List<HistoryRecord> records = historyManager.getRecords();

        double totalDown = 0;
        int downCount = 0;
        double totalUp = 0;
        int upCount = 0;

        for (HistoryRecord r : records) {
            tableModel.addRow(new Object[]{
                    r.getId(),
                    FormatUtils.formatDateTime(r.getTimestamp()),
                    r.getTestType() != null ? r.getTestType().getDisplayName() : "",
                    r.getServerAddress() + ":" + r.getServerPort(),
                    FormatUtils.formatBytes(r.getTotalBytes()),
                    FormatUtils.formatDuration(r.getDurationMillis()),
                    FormatUtils.formatMbps(r.getAvgSpeedMbps()),
                    FormatUtils.formatMbps(r.getPeakSpeedMbps()),
                    FormatUtils.formatLatency(r.getPingMs()),
                    r.getStatus()
            });

            if (r.getTestType() == netpulse.protocol.TestType.DOWNLOAD) {
                totalDown += r.getAvgSpeedMbps();
                downCount++;
            } else if (r.getTestType() == netpulse.protocol.TestType.UPLOAD) {
                totalUp += r.getAvgSpeedMbps();
                upCount++;
            }
        }

        String avgDownStr = downCount > 0 ? FormatUtils.formatMbps(totalDown / downCount) : "N/A";
        String avgUpStr = upCount > 0 ? FormatUtils.formatMbps(totalUp / upCount) : "N/A";

        summaryLabel.setText(String.format("Total Records: %d  |  Avg Download: %s  |  Avg Upload: %s",
                records.size(), avgDownStr, avgUpStr));
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("netpulse_history_export.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                historyManager.exportToCsv(fc.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Test history successfully exported to:\n" + fc.getSelectedFile().getAbsolutePath(),
                        "Export Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to export CSV: " + ex.getMessage(),
                        "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void clearHistory() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to clear all speed test history?",
                "Confirm Clear", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            historyManager.clearHistory();
            loadTableData();
        }
    }
}
