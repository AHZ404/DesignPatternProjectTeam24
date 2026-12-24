package app;

import ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

/** The first window: choose who you are, then log in. Only the admin needs a password. */
public final class LoginWindow extends JFrame {
    private final App app;
    private final JLabel question = Theme.label(" ", 13, true, Color.BLACK);
    private final JPasswordField password = new JPasswordField();
    private final JComboBox<Object> accounts = new JComboBox<>();
    private final JLabel error = Theme.label(" ", 12, true, Theme.RED);
    private final JButton create = Theme.button("Create a new account", this::createAccount);
    private UserType type;

    public LoginWindow(App app) {
        super("Log in");
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(28, 34, 26, 34));
        add(panel, Theme.label("Non-Profit Organization", 22, true, Theme.PRIMARY), 4);
        add(panel, Theme.label("Who is logging in?", 14, false, Theme.MUTED), 16);

        JPanel types = new JPanel(new GridLayout(2, 2, 10, 10));
        ButtonGroup group = new ButtonGroup();
        for (UserType option : UserType.values()) {
            JToggleButton button = new JToggleButton(option.label());
            button.putClientProperty("FlatLaf.style", "selectedBackground: #1F6F5C; selectedForeground: #FFFFFF; font: bold +1");
            button.setPreferredSize(new Dimension(165, 48));
            button.addActionListener(e -> choose(option));
            group.add(button);
            types.add(button);
            if (option == UserType.ADMIN) button.setSelected(true);
        }
        add(panel, types, 20);
        add(panel, question, 6);
        add(panel, password, 0);
        add(panel, accounts, 6);
        add(panel, error, 8);

        JPanel buttons = new JPanel(new GridLayout(1, 0, 10, 0));
        JButton login = Theme.primaryButton("Log in", this::login);
        login.setPreferredSize(new Dimension(160, 36));
        buttons.add(create);
        buttons.add(login);
        add(panel, buttons, 0);

        setContentPane(panel);
        getRootPane().setDefaultButton(login);
        choose(UserType.ADMIN);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private static void add(JPanel panel, JComponent part, int space) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(part);
        panel.add(Box.createVerticalStrut(space));
    }

    private void choose(UserType chosen) {
        type = chosen;
        boolean admin = chosen == UserType.ADMIN;
        List<?> options = app.accountsOf(chosen);
        question.setText(admin ? "Admin password" : options.isEmpty() ? "There are no accounts yet" : "Your account");
        accounts.removeAllItems();
        options.forEach(accounts::addItem);
        password.setVisible(admin);
        accounts.setVisible(!admin && !options.isEmpty());
        create.setVisible(!admin);
        error.setText(" ");
        pack();
    }

    private void login() {
        try {
            if (type == UserType.ADMIN) app.openAdmin(new String(password.getPassword()));
            else if (accounts.getSelectedItem() == null) throw new IllegalStateException("Create an account first.");
            else app.openAccount(accounts.getSelectedItem());
            dispose();
        } catch (RuntimeException ex) {
            error.setText(ex.getMessage());
            pack();
        }
    }

    private void createAccount() {
        Object account = app.createAccount(this, type);
        if (account == null) return;
        choose(type);
        accounts.setSelectedItem(account);
        login();
    }
}
