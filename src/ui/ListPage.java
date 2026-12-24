package ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * A screen that shows a list of records in a searchable table.
 * The buttons under the table work on the selected row, and are only enabled when the action is allowed for it.
 */
public abstract class ListPage<T> extends Page {
    private final JTable table = new JTable();
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField search = new JTextField(22);
    private final JLabel count = Theme.label("", 12, false, Theme.MUTED);
    private final CardLayout cards = new CardLayout();
    private final JPanel center = new JPanel(cards);
    private final JLabel empty = Theme.label("", 14, false, Theme.MUTED);
    private final JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel selection = Theme.label("Select a row to use these buttons", 12, false, Theme.MUTED);
    private final List<Runnable> buttonUpdates = new ArrayList<>();
    private List<T> items = List.of();
    private boolean refreshing;

    protected ListPage(String title, String help, String emptyText, String... columns) {
        super(title, help);
        model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        sorter = new TableRowSorter<>(model);
        for (int i = 0; i < columns.length; i++) sorter.setComparator(i, ListPage::compareCells);
        table.setModel(model);
        table.setRowSorter(sorter);
        table.setRowHeight(32);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(table.getFont().deriveFont(Font.BOLD));
        ((JLabel) table.getTableHeader().getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);
        table.getSelectionModel().addListSelectionListener(e -> { if (!refreshing) updateButtons(); });

        empty.setText(emptyText);
        empty.setHorizontalAlignment(JLabel.CENTER);
        empty.setOpaque(true);
        empty.setBackground(Color.WHITE);
        empty.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Color.WHITE);
        center.add(scroll, "table");
        center.add(empty, "empty");

        search.putClientProperty("JTextField.placeholderText", "Search this list");
        search.putClientProperty("JTextField.showClearButton", true);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filter(); }
            @Override public void removeUpdate(DocumentEvent e) { filter(); }
            @Override public void changedUpdate(DocumentEvent e) { filter(); }
        });
        JPanel searchRow = new JPanel(new BorderLayout());
        searchRow.add(search, BorderLayout.WEST);
        searchRow.add(count, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.add(selection, BorderLayout.NORTH);
        rowButtons.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        bottom.add(rowButtons, BorderLayout.CENTER);
        bottom.setVisible(false); // shown when the first row button is added

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.add(searchRow, BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);
        body.add(bottom, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);
    }

    /** The records to list. */
    protected abstract List<T> items();

    /** The cells of one record, in the same order as the columns. */
    protected abstract Object[] row(T item);

    /** Adds a button for the selected row. The tooltip explains when it can be used. */
    protected JButton rowButton(String text, String tooltip, Predicate<T> allowed, Consumer<T> action) {
        return rowsButton(text, tooltip, allowed, selected -> action.accept(selected.get(0)));
    }

    /** The same, for screens where several rows can be selected. */
    protected JButton rowsButton(String text, String tooltip, Predicate<T> allowed, Consumer<List<T>> action) {
        JButton button = Theme.button(text, () -> run(null, () -> action.accept(selected())));
        button.setToolTipText(tooltip);
        button.setEnabled(false);
        buttonUpdates.add(() -> {
            List<T> selected = selected();
            button.setEnabled(!selected.isEmpty() && selected.stream().allMatch(allowed));
        });
        rowButtons.add(button);
        rowButtons.getParent().setVisible(true);
        return button;
    }

    protected void allowSelectingSeveralRows() {
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        selection.setText("Select one or more rows (hold Ctrl or Shift) to use these buttons");
    }

    protected List<T> selected() {
        List<T> result = new ArrayList<>();
        for (int row : table.getSelectedRows()) result.add(items.get(table.convertRowIndexToModel(row)));
        return result;
    }

    @Override
    public void refresh() {
        int[] selectedRows = table.getSelectedRows();
        List<Object> selectedIds = new ArrayList<>();
        for (int row : selectedRows) selectedIds.add(id(items.get(table.convertRowIndexToModel(row))));

        refreshing = true;
        items = List.copyOf(items());
        model.setRowCount(0);
        for (T item : items) model.addRow(row(item));
        for (int i = 0; i < items.size(); i++) { // keep the same records selected
            int viewRow = selectedIds.contains(id(items.get(i))) ? table.convertRowIndexToView(i) : -1;
            if (viewRow >= 0) table.addRowSelectionInterval(viewRow, viewRow);
        }
        refreshing = false;
        fitColumns();
        filter();
        updateButtons();
    }

    /** Identifies a record, so that it stays selected after a refresh. */
    protected abstract Object id(T item);

    private void filter() {
        String text = search.getText().trim();
        sorter.setRowFilter(text.isEmpty() ? null : new RowFilter<>() {
            private final Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                for (int i = 0; i < entry.getValueCount(); i++)
                    if (pattern.matcher(Theme.display(entry.getValue(i))).find()) return true;
                return false;
            }
        });
        cards.show(center, items.isEmpty() ? "empty" : "table");
        count.setText(table.getRowCount() + " of " + items.size());
    }

    /** Gives every column the width that its longest text needs. */
    private void fitColumns() {
        for (int column = 0; column < table.getColumnCount(); column++) {
            FontMetrics font = table.getTableHeader().getFontMetrics(table.getTableHeader().getFont());
            int width = font.stringWidth(table.getColumnName(column));
            for (int row = 0; row < model.getRowCount(); row++)
                width = Math.max(width, font.stringWidth(Theme.display(model.getValueAt(row, column))));
            table.getColumnModel().getColumn(column).setPreferredWidth(Math.min(width, 300) + 24);
        }
    }

    private void updateButtons() { buttonUpdates.forEach(Runnable::run); }

    @SuppressWarnings("unchecked")
    private static int compareCells(Object a, Object b) {
        if (a instanceof Comparable && a.getClass() == b.getClass()) return ((Comparable<Object>) a).compareTo(b);
        return Theme.display(a).compareToIgnoreCase(Theme.display(b));
    }

    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, Theme.display(value), selected, false, row, column);
            boolean status = value instanceof Enum<?>;
            setForeground(status ? Theme.statusColor((Enum<?>) value) : Color.BLACK);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            setToolTipText(getText().isEmpty() ? null : getText());
            return this;
        }
    }
}
