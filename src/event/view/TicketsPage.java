package event.view;

import event.controller.EventController;
import event.model.Event;
import event.model.EventRegistration;
import ui.ListPage;

import java.time.LocalDateTime;
import java.util.List;

/** Event tickets. The admin checks people in; other users see and cancel their own tickets. */
public final class TicketsPage extends ListPage<EventRegistration> {
    private final EventController controller;

    public TicketsPage(EventController controller, boolean admin) {
        super(admin ? "Tickets" : "My tickets",
                admin ? "Everyone who signed up for an event. Check people in when they arrive." : "The events you signed up for.",
                "No tickets yet. Sign up on the Events screen.",
                "Ticket", "Event", "Starts", "Name", "Signed up", "Attended");
        this.controller = controller;

        if (admin) {
            rowButton("Check in", "Only after the event has started", t -> !t.attended() && started(t),
                    t -> run(t.name() + " is checked in.", () -> controller.checkIn(t)));
            rowButton("Undo check-in", "Only for people who are checked in", t -> t.attended() && started(t),
                    t -> run("The check-in of " + t.name() + " was undone.", () -> controller.undoCheckIn(t)));
        }
        rowButton("Cancel ticket", "Only before the event ends, and before check-in",
                t -> !t.attended() && controller.getEvent(t.eventId()).open(), t -> {
            if (confirm("Cancel the ticket " + t.ticket() + "?")) run("Ticket cancelled.", () -> controller.withdraw(t));
        });
    }

    private boolean started(EventRegistration t) {
        Event event = controller.getEvent(t.eventId());
        return event.status() == Event.Status.SCHEDULED && !LocalDateTime.now().isBefore(event.start());
    }

    @Override protected List<EventRegistration> items() { return controller.tickets(); }
    @Override protected Object id(EventRegistration t) { return t.id(); }
    @Override protected Object[] row(EventRegistration t) {
        Event event = controller.getEvent(t.eventId());
        return new Object[]{t.ticket(), event.title(), event.start(), t.name(), t.registeredAt(), t.attended() ? "Yes" : "No"};
    }
}
