package app;

import facade.AdminDashboardFacade;
import ui.Page;
import ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.function.Consumer;

/** The admin's first screen. All numbers come from one object: the facade. */
public final class DashboardPage extends Page {
    private final AdminDashboardFacade facade;
    private final Consumer<String> openPage;
    private final JPanel cards = new JPanel(new GridLayout(0, 3, 14, 14));

    public DashboardPage(AdminDashboardFacade facade, Consumer<String> openPage) {
        super("Dashboard", "What is happening in the organization, and what needs your attention.");
        this.facade = facade;
        this.openPage = openPage;
        JPanel top = new JPanel(new BorderLayout());
        top.add(cards, BorderLayout.NORTH);
        add(top, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        cards.removeAll();
        addCard("Hours waiting for approval", facade.hoursWaitingForApproval(), "Review hours", "Volunteer hours");
        addCard("Open requests for help", facade.openRequests(), "See requests", "Requests");
        addCard("Events open for sign-up", facade.eventsOpenForSignUp(), "See events", "Events");
        addCard("Completed donations", facade.completedDonations(), "See donations", "Donations");
        addCard("Messages not delivered", facade.failedMessages(), "See messages", "Messages");
        cards.revalidate();
    }

    private void addCard(String text, long number, String buttonText, String page) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(16, 18, 14, 18)));
        JLabel value = Theme.label(String.valueOf(number), 30, true, Theme.PRIMARY);
        JButton button = Theme.button(buttonText, () -> openPage.accept(page));
        card.add(value, BorderLayout.NORTH);
        card.add(Theme.label(text, 14, false, Color.BLACK), BorderLayout.CENTER);
        card.add(button, BorderLayout.SOUTH);
        cards.add(card);
    }
}
