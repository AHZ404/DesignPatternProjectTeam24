package app;

import database.JsonRepository;
import ui.Page;
import ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The window after login: a menu on the left, and the chosen page on the right. */
public final class MainWindow extends JFrame {
    private final JPanel menu = new JPanel();
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, JToggleButton> menuButtons = new LinkedHashMap<>();
    private final List<Page> pages = new ArrayList<>();
    private final Runnable onLogout;

    public MainWindow(String userName, String role, Runnable onLogout) {
        super("Non-Profit Organization Management System");
        this.onLogout = onLogout;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Color.WHITE);
        menu.setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 10));
        JScrollPane menuScroll = new JScrollPane(menu, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        menuScroll.setBorder(null);
        menuScroll.getVerticalScrollBar().setUnitIncrement(12);

        JPanel user = new JPanel(new BorderLayout(0, 2));
        user.setBackground(Color.WHITE);
        user.setBorder(BorderFactory.createEmptyBorder(18, 20, 10, 14));
        user.add(Theme.label(userName, 16, true, Color.BLACK), BorderLayout.NORTH);
        user.add(Theme.label(role, 12, false, Theme.MUTED), BorderLayout.SOUTH);

        JPanel logout = new JPanel(new BorderLayout());
        logout.setBackground(Color.WHITE);
        logout.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        logout.add(Theme.button("Log out", this::logOut));

        JPanel left = new JPanel(new BorderLayout());
        left.setPreferredSize(new Dimension(215, 0));
        left.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));
        left.add(user, BorderLayout.NORTH);
        left.add(menuScroll, BorderLayout.CENTER);
        left.add(logout, BorderLayout.SOUTH);
        add(left, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        setSize(1240, 800);
        setMinimumSize(new Dimension(1080, 620));
        setLocationRelativeTo(null);
    }

    public MainWindow section(String name) {
        JLabel label = Theme.label(name.toUpperCase(), 11, true, Theme.MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(8, 6, 2, 0));
        menu.add(label);
        return this;
    }

    public MainWindow page(Page page) {
        String title = page.getTitle();
        JToggleButton button = new JToggleButton(title);
        button.putClientProperty("JButton.buttonType", "toolBarButton");
        button.putClientProperty("FlatLaf.style", "toolbar.selectedBackground: #D3E9E1; font: +1");
        button.setHorizontalAlignment(JToggleButton.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27));
        button.setMinimumSize(new Dimension(0, 27));
        button.setPreferredSize(new Dimension(180, 27));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> open(title));
        group.add(button);
        menuButtons.put(title, button);
        menu.add(button);

        content.add(page, title);
        pages.add(page);
        page.refresh();
        JsonRepository.getInstance().registerObserver(page); // Observer: the page watches the database
        return this;
    }

    public void open(String title) {
        menuButtons.get(title).setSelected(true);
        for (Page page : pages) if (page.getTitle().equals(title)) page.opened();
        cards.show(content, title);
    }

    public void start() {
        open(pages.get(0).getTitle());
        setVisible(true);
    }

    public void logOut() { closeAfter(() -> { }); }

    /** Deletes the signed-in account and logs out. The pages stop watching first, because their data disappears. */
    public void closeAfter(Runnable deleteAccount) {
        JsonRepository database = JsonRepository.getInstance();
        pages.forEach(database::removeObserver);
        try {
            deleteAccount.run();
        } catch (RuntimeException ex) { // the account could not be deleted, so the window stays open
            pages.forEach(database::registerObserver);
            throw ex;
        }
        dispose();
        onLogout.run();
    }
}
