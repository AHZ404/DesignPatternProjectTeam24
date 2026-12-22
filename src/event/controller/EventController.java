package event.controller;

import communication.model.RecipientContact;
import event.model.Event;
import event.model.EventRegistration;
import event.service.EventService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public final class EventController {
    private final EventService service;
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    public EventController(EventService service) { this.service = service; }

    public boolean admin() { return service.admin(); }
    public List<Event> events() { return service.events(); }
    public List<EventRegistration> tickets(Event event) { return service.tickets(event.id()); }
    public int remaining(Event event) { return service.remaining(event); }
    public List<RecipientContact> attendees() { return service.attendees(); }

    public Event save(int id, String title, String type, String location, String description,
                      String start, String end, String capacity) {
        try {
            return service.save(new Event(id, title.trim(), type.trim(), location.trim(), description.trim(),
                    LocalDateTime.parse(start.trim(), TIME), LocalDateTime.parse(end.trim(), TIME),
                    Integer.parseInt(capacity.trim()), Event.Status.SCHEDULED));
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Use a valid date and time, e.g. 2027-03-21 14:30.");
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Capacity must be a whole number.");
        }
    }

    public String register(Event event, RecipientContact person) {
        EventRegistration ticket = admin()
                ? service.register(event.id(), person.getRole(), person.getId())
                : service.registerSelf(event.id());
        return "Registered " + ticket.name() + ". Ticket " + ticket.ticket();
    }

    public void withdraw(EventRegistration ticket) { service.withdraw(ticket.id()); }
    public void checkIn(EventRegistration ticket) { service.checkIn(ticket.id()); }
    public void undoCheckIn(EventRegistration ticket) { service.undoCheckIn(ticket.id()); }
    public String remind(Event event) { return service.remind(event.id()); }
    public String cancel(Event event) { return service.cancel(event.id()); }
    public void delete(Event event) { service.delete(event.id()); }
    public void complete(Event event) { service.complete(event.id()); }
}
