package ui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A form in its own window. Fields are added and read by their label.
 * If saving fails, the form stays open and shows the reason, so nothing has to be typed again.
 */
public final class FormDialog {
    private final String title;
    private final JPanel fields = new JPanel(new GridBagLayout());
    private final Map<String, JComponent> inputs = new LinkedHashMap<>();
    private final Map<String, Component[]> rows = new LinkedHashMap<>();
    private final JLabel error = Theme.label(" ", 13, true, Theme.RED);
    private JDialog dialog;
    private boolean saved;

    public FormDialog(String title) { this.title = title; }

    // ---- Adding fields ----

    public FormDialog text(String label, String value) { return add(label, new JTextField(value, 26)); }

    /** Selects an option in a choice field that was already added. */
    public FormDialog select(String label, Object value) {
        ((JComboBox<?>) inputs.get(label)).setSelectedItem(value);
        return this;
    }

    public FormDialog longText(String label) {
        JTextArea area = new JTextArea(5, 26);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return add(label, area);
    }

    public <T> FormDialog choice(String label, Collection<T> options) {
        JComboBox<Object> box = new JComboBox<>(options.toArray());
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                return super.getListCellRendererComponent(list, Theme.display(value), index, selected, focused);
            }
        });
        return add(label, box);
    }

    public FormDialog check(String label) { return add(label, new JCheckBox()); }

    public FormDialog date(String label, LocalDate value) { return add(label, spinner(value.atStartOfDay(), "yyyy-MM-dd")); }

    public FormDialog time(String label, LocalTime value) { return add(label, spinner(LocalDate.now().atTime(value), "HH:mm")); }

    public FormDialog dateTime(String label, LocalDateTime value) { return add(label, spinner(value, "yyyy-MM-dd HH:mm")); }

    private static JSpinner spinner(LocalDateTime value, String format) {
        JSpinner spinner = new JSpinner(new SpinnerDateModel());
        spinner.setEditor(new JSpinner.DateEditor(spinner, format));
        spinner.setValue(Date.from(value.atZone(ZoneId.systemDefault()).toInstant()));
        spinner.setToolTipText("Type it as " + format + ", or use the arrows");
        return spinner;
    }

    private FormDialog add(String label, JComponent input) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = inputs.size();
        c.insets = new Insets(6, 0, 6, 14);
        c.anchor = GridBagConstraints.NORTHWEST;
        JLabel name = new JLabel(label);
        name.setLabelFor(input);
        fields.add(name, c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new Insets(4, 0, 4, 0);
        c.fill = GridBagConstraints.HORIZONTAL;
        Component shown = input instanceof JTextArea ? new JScrollPane(input) : input;
        fields.add(shown, c);
        inputs.put(label, input);
        rows.put(label, new Component[]{name, shown});
        return this;
    }

    /** Shows a field only while the given choice has one of the given values. */
    public FormDialog showWhen(String label, String choiceLabel, Object... values) {
        JComboBox<?> choice = (JComboBox<?>) inputs.get(choiceLabel);
        Runnable update = () -> {
            boolean visible = Arrays.asList(values).contains(choice.getSelectedItem());
            for (Component part : rows.get(label)) part.setVisible(visible);
            if (dialog != null) dialog.pack();
        };
        choice.addActionListener(e -> update.run());
        update.run();
        return this;
    }

    // ---- Reading fields ----

    public String get(String label) {
        return ((javax.swing.text.JTextComponent) inputs.get(label)).getText().trim();
    }

    public String required(String label) {
        if (get(label).isEmpty()) throw new IllegalArgumentException("Fill in: " + label + ".");
        return get(label);
    }

    public List<String> list(String label) {
        return Arrays.stream(get(label).split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public int number(String label) {
        try { return Integer.parseInt(get(label)); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException(label + " must be a whole number."); }
    }

    public double decimal(String label) {
        try { return Double.parseDouble(get(label)); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException(label + " must be a number."); }
    }

    @SuppressWarnings("unchecked")
    public <T> T chosen(String label) { return (T) ((JComboBox<?>) inputs.get(label)).getSelectedItem(); }

    public boolean checked(String label) { return ((JCheckBox) inputs.get(label)).isSelected(); }

    public LocalDate dateOf(String label) { return dateTimeOf(label).toLocalDate(); }
    public LocalTime timeOf(String label) { return dateTimeOf(label).toLocalTime(); }

    public LocalDateTime dateTimeOf(String label) {
        JSpinner spinner = (JSpinner) inputs.get(label);
        try { spinner.commitEdit(); }
        catch (java.text.ParseException ex) { throw new IllegalArgumentException(label + " is not valid."); }
        return LocalDateTime.ofInstant(((Date) spinner.getValue()).toInstant(), ZoneId.systemDefault())
                .withSecond(0).withNano(0);
    }

    // ---- Showing the form ----

    /** Opens the form. Returns true when the user saved it, and false when they cancelled. */
    public boolean show(Component parent, String saveText, Runnable save) {
        dialog = new JDialog(parent == null ? null : SwingUtilities.getWindowAncestor(parent), title,
                Dialog.ModalityType.APPLICATION_MODAL);
        JButton saveButton = Theme.primaryButton(saveText, () -> {
            try {
                save.run();
                saved = true;
                dialog.dispose();
            } catch (RuntimeException ex) {
                error.setText("<html><body style='width:300px'>"
                        + ex.getMessage().replace("<", "&lt;").replace("\n", "<br>") + "</body></html>");
                dialog.pack();
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(Theme.button("Cancel", () -> dialog.dispose()));
        buttons.add(saveButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.add(error, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        content.add(Theme.label(title, 17, true, java.awt.Color.BLACK), BorderLayout.NORTH);
        content.add(fields, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(saveButton);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true); // waits here until the form is closed
        return saved;
    }
}
