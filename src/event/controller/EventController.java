package event.controller;

import communication.model.RecipientContact;
import event.model.Event;
import event.model.EventRegistration;
import event.service.EventService;

import java.time.LocalDateTime;
import java.util.List;

/** MVC Controller for events and tickets. */
public final class EventController {
    private final EventService service;

    public EventController(EventService service) { this.service = service; }

    public List<Event> events() { return service.events(); }
    public List<EventRegistration> tickets() { return service.tickets(); }
    public int remaining(Event event) { return service.remaining(event); }
    public List<RecipientContact> attendees() { return service.attendees(); }

    public Event getEvent(int id) {
        return events().stream().filter(e -> e.id() == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));
    }

    /** An ID of zero creates a new event. */
    public Event save(int id, String title, String type, String location, String description,
                      LocalDateTime start, LocalDateTime end, int capacity) {
        return service.save(new Event(id, title, type, location, description, start, end,
                capacity, Event.Status.SCHEDULED));
    }

    public EventRegistration registerSelf(Event event) { return service.registerSelf(event.id()); }

    public EventRegistration register(Event event, RecipientContact person) {
        return service.register(event.id(), person.getRole(), person.getId());
    }

    public void withdraw(EventRegistration ticket) { service.withdraw(ticket.id()); }
    public String attendanceReport(Event event) {
        if (!service.admin()) throw new SecurityException("Administrator access required.");
        List<EventRegistration> registered = tickets().stream().filter(t -> t.eventId() == event.id()).toList();
        long present = registered.stream().filter(EventRegistration::attended).count();
        StringBuilder report = new StringBuilder(event.title() + "  " + event.start() + "\n");
        report.append("Checked in ").append(present).append(" of ").append(registered.size()).append("\n\n");
        for (EventRegistration ticket : registered)
            report.append(ticket.ticket()).append("  ").append(ticket.name())
                    .append(ticket.attended() ? "  Present" : "  No check-in").append("\n");
        return report.toString();
    }

    public void checkIn(EventRegistration ticket) { service.checkIn(ticket.id()); }
    public void undoCheckIn(EventRegistration ticket) { service.undoCheckIn(ticket.id()); }
    public String remind(Event event) { return service.remind(event.id()); }
    public String cancel(Event event) { return service.cancel(event.id()); }
    public void delete(Event event) { service.delete(event.id()); }
    public void complete(Event event) { service.complete(event.id()); }
}
