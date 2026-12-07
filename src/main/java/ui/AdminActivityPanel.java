package ui;

import model.AdminActivityEntry;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class AdminActivityPanel extends JPanel {
    private static final String[] ACTIONS = {
            "All actions", "APPROVED", "REJECTED", "RETURNED", "EXTENDED",
            "ITEM_ADDED", "ITEM_EDITED", "LOGIN", "LOGOUT", "BACKUP"
    };
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm:ss a").withZone(ZoneId.systemDefault());
    private static final String[] COLUMNS = {"Time", "Administrator", "Action", "Request #", "Details"};

    private final BorrowingSystem system;
    private final JTextField search = new JTextField(22);
    private final JComboBox<String> actionFilter = new JComboBox<>(ACTIONS);
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<AdminActivityEntry> entries = List.of();

    AdminActivityPanel(BorrowingSystem system) {
        super(new BorderLayout(0, 8));
        this.system = system;
        setBackground(UiStyles.CARD_BG);
        setBorder(UiStyles.cardBorder());
        configureTable();
        add(buildToolbar(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    void refresh() {
        entries = system.getActivityLog();
        render();
    }

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setBackground(UiStyles.CARD_BG);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setBackground(UiStyles.CARD_BG);
        UiStyles.styleInput(search);
        search.setToolTipText("Search administrator activity");
        UiStyles.styleComboBox(actionFilter);
        JButton export = new JButton("Export CSV");
        UiStyles.styleSecondaryButton(export);
        export.addActionListener(event -> exportCsv());
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                render();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                render();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                render();
            }
        });
        actionFilter.addActionListener(event -> render());
        filters.add(new JLabel("Search:"));
        filters.add(search);
        filters.add(new JLabel("Action:"));
        filters.add(actionFilter);
        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(export, BorderLayout.EAST);
        return toolbar;
    }

    private void configureTable() {
        table.setFont(UiStyles.FONT_TABLE);
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setFont(UiStyles.FONT_BOLD);
        table.getTableHeader().setBackground(UiStyles.TABLE_HEADER_BG);
        table.getTableHeader().setForeground(UiStyles.TEXT_SECONDARY);
        table.getTableHeader().setReorderingAllowed(false);
    }

    private List<AdminActivityEntry> filteredEntries() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        String selectedAction = String.valueOf(actionFilter.getSelectedItem());
        List<AdminActivityEntry> filtered = new ArrayList<>();
        for (AdminActivityEntry entry : entries) {
            if (!"All actions".equals(selectedAction) && !selectedAction.equals(entry.action())) {
                continue;
            }
            String content = entry.timestamp() + " " + entry.adminUsername() + " "
                    + entry.action() + " " + entry.requestId() + " " + entry.details();
            if (query.isEmpty() || content.toLowerCase(Locale.ROOT).contains(query)) {
                filtered.add(entry);
            }
        }
        return filtered;
    }

    private void render() {
        model.setRowCount(0);
        for (AdminActivityEntry entry : filteredEntries()) {
            String timestamp = DISPLAY_FORMAT.format(Instant.parse(entry.timestamp()));
            model.addRow(new Object[]{
                    timestamp,
                    entry.adminUsername(),
                    entry.action(),
                    entry.requestId() == null ? "-" : entry.requestId(),
                    entry.details()
            });
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Activity Log");
        chooser.setSelectedFile(new java.io.File("ccs_activity_log.csv"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = chooser.getSelectedFile().toPath();
        if (!destination.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            destination = destination.resolveSibling(destination.getFileName() + ".csv");
        }
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            writer.write("Time,Administrator,Action,Request #,Details");
            writer.newLine();
            for (AdminActivityEntry entry : filteredEntries()) {
                writeCsvRow(writer, List.of(
                        DISPLAY_FORMAT.format(Instant.parse(entry.timestamp())),
                        entry.adminUsername(),
                        entry.action(),
                        entry.requestId() == null ? "" : entry.requestId().toString(),
                        entry.details()
                ));
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Activity export failed: " + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void writeCsvRow(BufferedWriter writer, List<String> values) throws IOException {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                writer.write(',');
            }
            writer.write('"');
            writer.write(values.get(index).replace("\"", "\"\""));
            writer.write('"');
        }
        writer.newLine();
    }
}
