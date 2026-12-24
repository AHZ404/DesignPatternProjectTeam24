package event.view;

import communication.model.RecipientContact;
import event.controller.EventController;
import event.model.Event;
import event.model.EventRegistration;
import ui.FormDialog;
import ui.ListPage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** The list of events. The admin manages them; other users sign up. */
public final class EventsPage extends ListPage<Event> {
    private final EventController controller;

    public EventsPage(EventController controller, boolean admin) {
        super("Events", admin ? "Plan events, sign people up and send reminders. Check-in is on the Tickets screen."
                        : "Select an event and click \"Sign up\" to get a ticket.",
                admin ? "No events yet. Click \"Add event\" to create the first one." : "There are no events yet.",
                "Event", "Type", "Location", "Starts", "Ends", "Free places", "Status");
        this.controller = controller;

        if (!admin) {
            rowButton("Sign up", "Only for open events with free places", this::canRegister, e -> {
                EventRegistration ticket = controller.registerSelf(e);
                showSuccess("You are signed up for " + e.title() + ". Your ticket is " + ticket.ticket() + ".");
            });
            return;
        }
        mainButton("+ Add event", this::add);
        topButton("Attendance", "Select an event to see its attendance report", () -> {
            if (selected().isEmpty()) throw new IllegalStateException("Select an event first.");
            showText("Attendance report", controller.attendanceReport(selected().get(0)));
        });
        rowButton("Sign someone up", "Only for open events with free places", this::canRegister, this::register);
        rowButton("Edit", "Only for scheduled events", Event::open, this::edit);
        rowButton("Send reminder", "Send a message to everyone who is signed up", Event::open,
                e -> showSuccess("Reminder. " + controller.remind(e)));
        rowButton("Complete", "Only for events that have started",
                e -> scheduled(e) && !LocalDateTime.now().isBefore(e.start()), e -> {
            if (confirm("Complete " + e.title() + "? Check-in will be closed."))
                run(e.title() + " is completed.", () -> controller.complete(e));
        });
        rowButton("Cancel event", "Everyone who is signed up will be notified", EventsPage::scheduled, e -> {
            if (confirm("Cancel " + e.title() + " and notify everyone who is signed up?")) showSuccess(controller.cancel(e));
        });
        rowButton("Delete", "Only for events without tickets or tasks", EventsPage::scheduled, e -> {
            if (confirm("Delete " + e.title() + "?")) run("Deleted " + e.title() + ".", () -> controller.delete(e));
        });
    }

    private static boolean scheduled(Event e) { return e.status() == Event.Status.SCHEDULED; }
    private boolean canRegister(Event e) { return e.open() && controller.remaining(e) > 0; }

    @Override protected List<Event> items() { return controller.events(); }
    @Override protected Object id(Event e) { return e.id(); }
    @Override protected Object[] row(Event e) {
        return new Object[]{e.title(), e.type(), e.location(), e.start(), e.end(),
                controller.remaining(e) + " of " + e.capacity(), e.status()};
    }

    private void add() {
        LocalDateTime start = LocalDate.now().plusDays(7).atTime(10, 0);
        if (save(new FormDialog("Add event"), 0, "", "Workshop", "", start, start.plusHours(3), 20, ""))
            showSuccess("Event added.");
    }

    private void edit(Event e) {
        if (save(new FormDialog("Edit " + e.title()), e.id(), e.title(), e.type(), e.location(), e.start(), e.end(),
                e.capacity(), e.description()))
            showSuccess("Event saved. People who are signed up were told about any changes.");
    }

    private boolean save(FormDialog form, int id, String title, String type, String location,
                         LocalDateTime start, LocalDateTime end, int places, String description) {
        form.text("Title", title).text("Type", type).text("Location", location)
                .dateTime("Starts", start).dateTime("Ends", end)
                .text("Places", String.valueOf(places)).text("Description", description);
        return form.show(this, "Save event", () -> controller.save(id, form.required("Title"), form.required("Type"),
                form.required("Location"), form.get("Description"), form.dateTimeOf("Starts"), form.dateTimeOf("Ends"),
                form.number("Places")));
    }

    private void register(Event e) {
        List<RecipientContact> people = controller.attendees();
        if (people.isEmpty()) throw new IllegalStateException("Add a donor, volunteer or beneficiary first.");
        FormDialog form = new FormDialog("Sign someone up for " + e.title()).choice("Person", people);
        if (form.show(this, "Sign up", () -> controller.register(e, form.chosen("Person"))))
            showSuccess("Signed up. The ticket is on the Tickets screen.");
    }
}
