package event.view;

import communication.model.RecipientContact;
import database.DatabaseObserver;
import event.controller.EventController;
import event.model.Event;
import event.model.EventRegistration;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.List;
import static event.controller.EventController.TIME;

public final class EventPanel extends JPanel implements DatabaseObserver {
    private final EventController controller;
    private final JTable events = table("ID", "Event", "Type", "Location", "Start", "End", "Capacity", "Free", "Status");
    private final JTable tickets = table("Ticket", "Name", "Role", "Registered", "Present");
    private final JLabel detail = new JLabel();
    private final JLabel totals = new JLabel();
    private List<Event> rows = List.of();
    private List<EventRegistration> registrations = List.of();

    public EventPanel(EventController controller) {
        super(new BorderLayout(8, 8));
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel actions = new JPanel();
        if (controller.admin()) {
            actions.add(button("Create", () -> edit(null)));
            actions.add(button("Edit", () -> edit(selected())));
            actions.add(button("Send reminders", () -> message(controller.remind(selected()))));
            actions.add(button("Complete", () -> {
                Event event = selected();
                if (confirm("Finish " + event + " and lock attendance?")) controller.complete(event);
            }));
            actions.add(button("Cancel event", () -> {
                Event event = selected();
                if (confirm("Cancel " + event + " and notify attendees?")) message(controller.cancel(event));
            }));
            actions.add(button("Delete", () -> {
                Event event = selected();
                if (confirm("Delete " + event + "?")) controller.delete(event);
            }));
        }
        actions.add(button("Register", this::register));
        actions.add(button("Refresh", this::databaseChanged));
        add(actions, BorderLayout.NORTH);

        JPanel upper = new JPanel(new BorderLayout());
        upper.add(new JScrollPane(events), BorderLayout.CENTER);
        upper.add(detail, BorderLayout.SOUTH);
        JPanel lower = new JPanel(new BorderLayout());
        lower.add(totals, BorderLayout.NORTH);
        lower.add(new JScrollPane(tickets), BorderLayout.CENTER);
        JPanel controls = new JPanel();
        controls.add(button("Cancel registration", () -> {
            EventRegistration r = ticket();
            if (confirm("Release ticket " + r.ticket() + "?")) controller.withdraw(r);
        }));
        if (controller.admin()) {
            controls.add(button("Check in", () -> controller.checkIn(ticket())));
            controls.add(button("Undo check-in", () -> {
                EventRegistration r = ticket();
                if (confirm("Undo check-in for " + r.ticket() + "?")) controller.undoCheckIn(r);
            }));
        }
        lower.add(controls, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, upper, lower);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);
        events.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showTickets();
        });
        databaseChanged();
    }

    private static JTable table(String... columns) {
        JTable table = new JTable(new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        return table;
    }

    private JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> {
            try { action.run(); }
            catch (RuntimeException error) {
                JOptionPane.showMessageDialog(this, error.getMessage(), "Events", JOptionPane.ERROR_MESSAGE);
            }
        });
        return button;
    }

    private void message(String text) { JOptionPane.showMessageDialog(this, text); }
    private boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(this, text, "Events", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private Event selected() {
        if (events.getSelectedRow() < 0) throw new IllegalStateException("Select an event first.");
        return rows.get(events.getSelectedRow());
    }

    private EventRegistration ticket() {
        if (tickets.getSelectedRow() < 0) throw new IllegalStateException("Select a ticket first.");
        return registrations.get(tickets.getSelectedRow());
    }

    @Override public void databaseChanged() {
        int previous = events.getSelectedRow() < 0 ? -1 : selected().id();
        DefaultTableModel model = (DefaultTableModel) events.getModel();
        model.setRowCount(0);
        rows = controller.events();
        int index = 0;
        for (Event event : rows) {
            if (event.id() == previous) index = model.getRowCount();
            model.addRow(new Object[]{event.id(), event.title(), event.type(), event.location(),
                    TIME.format(event.start()), TIME.format(event.end()), event.capacity(),
                    controller.remaining(event), event.status()});
        }
        if (rows.isEmpty()) showTickets();
        else events.setRowSelectionInterval(index, index);
    }

    private void showTickets() {
        DefaultTableModel model = (DefaultTableModel) tickets.getModel();
        model.setRowCount(0);
        detail.setText(" ");
        totals.setText("Select an event to see tickets.");
        if (events.getSelectedRow() < 0) return;
        Event event = selected();
        detail.setText("Description: " + event.description());
        registrations = controller.tickets(event);
        int present = 0;
        for (EventRegistration r : registrations) {
            if (r.attended()) present++;
            model.addRow(new Object[]{r.ticket(), r.name(), r.role(), TIME.format(r.registeredAt()),
                    r.attended() ? "Yes" : "No"});
        }
        totals.setText(controller.admin() ? "Registered: " + registrations.size() + "    Present: " + present
                : "My tickets for " + event.title());
    }

    private void register() {
        Event event = selected();
        RecipientContact person = null;
        if (controller.admin()) {
            List<RecipientContact> people = controller.attendees();
            if (people.isEmpty()) throw new IllegalStateException("Create a user account first.");
            person = (RecipientContact) JOptionPane.showInputDialog(this, "Choose an attendee",
                    event.title(), JOptionPane.PLAIN_MESSAGE, null, people.toArray(), people.get(0));
            if (person == null) return;
        }
        message(controller.register(event, person));
    }

    private void edit(Event event) {
        boolean creating = event == null;
        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);
        String[] labels = {"Title", "Type", "Location", "Description", "Start (yyyy-MM-dd HH:mm)",
                "End (yyyy-MM-dd HH:mm)", "Capacity"};
        String[] values = creating
                ? new String[]{"", "Workshop", "", "", TIME.format(tomorrow), TIME.format(tomorrow.plusHours(2)), "20"}
                : new String[]{event.title(), event.type(), event.location(), event.description(),
                    TIME.format(event.start()), TIME.format(event.end()), String.valueOf(event.capacity())};
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        JTextField[] fields = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]));
            fields[i] = new JTextField(values[i], 23);
            form.add(fields[i]);
        }
        while (JOptionPane.showConfirmDialog(this, form, creating ? "New event" : "Edit event",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Event saved = controller.save(creating ? 0 : event.id(), fields[0].getText(), fields[1].getText(),
                        fields[2].getText(), fields[3].getText(), fields[4].getText(), fields[5].getText(),
                        fields[6].getText());
                int row = rows.indexOf(saved);
                if (row >= 0) events.setRowSelectionInterval(row, row);
                return;
            } catch (IllegalArgumentException error) { message(error.getMessage()); }
        }
    }
}
