package ui;

import database.DatabaseObserver;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;

/**
 * Base of every screen: a title, one line of help, the main buttons, and a message bar that says what happened.
 * DESIGN PATTERN: Observer (Concrete Observer). databaseChanged() refreshes the screen after every saved change.
 */
public abstract class Page extends JPanel implements DatabaseObserver {
    private final String title;
    private final JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JLabel message = new JLabel(" ");

    protected Page(String title, String help) {
        super(new BorderLayout(0, 12));
        this.title = title;
        setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.label(title, 22, true, Color.BLACK));
        text.add(Box.createVerticalStrut(4));
        text.add(Theme.label(help, 13, false, Theme.MUTED));

        message.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        message.setFont(message.getFont().deriveFont(Font.BOLD, 13f));

        JPanel header = new JPanel(new BorderLayout());
        header.add(text, BorderLayout.CENTER);
        header.add(topButtons, BorderLayout.EAST);
        header.add(message, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
    }

    public String getTitle() { return title; }

    /** Reloads what the screen shows. */
    public abstract void refresh();

    @Override
    public void databaseChanged() { refresh(); }

    protected JButton mainButton(String text, Runnable action) {
        JButton button = Theme.primaryButton(text, () -> run(null, action));
        topButtons.add(button);
        return button;
    }

    protected JButton topButton(String text, String tooltip, Runnable action) {
        JButton button = Theme.button(text, () -> run(null, action));
        button.setToolTipText(tooltip);
        topButtons.add(button);
        return button;
    }

    /** Runs an action, then shows a green success message, or a red message that explains the problem. */
    protected void run(String success, Runnable action) {
        try {
            action.run();
            if (success != null) showSuccess(success);
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
        if (isShowing()) refresh();
    }

    protected void showSuccess(String text) { show("✓  " + text, Theme.GREEN); }
    protected void showError(String text) { show("✕  " + text, Theme.RED); }

    private void show(String text, Color color) {
        message.setForeground(color);
        message.setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>") + "</html>");
    }

    public String getMessage() { return message.getText(); }

    /** Called when the user opens this screen from the menu. */
    public void opened() {
        message.setText(" ");
        refresh();
    }

    protected boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(this, question, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Shows a document or report in its own window. */
    protected void showText(String heading, String text) {
        int longestLine = text.lines().mapToInt(String::length).max().orElse(0);
        JTextArea area = new JTextArea(text, 16, Math.max(60, Math.min(longestLine + 2, 110)));
        area.setEditable(false);
        area.setCaretPosition(0);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setMargin(new Insets(10, 12, 10, 12));
        int choice = JOptionPane.showOptionDialog(this, new JScrollPane(area), heading,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new String[]{"Print", "Close"}, "Close");
        if (choice == 0) {
            try {
                area.print();
            } catch (java.awt.print.PrinterException ex) {
                showError("Could not print the document. " + ex.getMessage());
            }
        }
    }

    /** Shows a question with several buttons. Returns the text of the button that was clicked, or "Close". */
    protected String ask(String heading, String text, String... buttons) {
        int choice = JOptionPane.showOptionDialog(this, text, heading, JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, buttons, buttons[buttons.length - 1]);
        return choice < 0 ? "Close" : buttons[choice];
    }

    /** Opens any component, such as another page, in its own window. */
    protected void showDialog(String heading, Component content) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), heading, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.add(content);
        dialog.setSize(new Dimension(820, 520));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
