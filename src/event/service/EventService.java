package event.service;

import communication.model.*;
import communication.service.CommunicationService;
import database.Database;
import volunteer.model.TaskStatus;
import database.JsonRepository;
import event.model.Event;
import event.model.EventRegistration;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EventService {
    private final JsonRepository repository;
    private final CommunicationService communication;
    private final RecipientRole role;
    private final int userId;

    // Main supplies the signed-in account once per window.
    public EventService(JsonRepository repository, CommunicationService communication,
                        RecipientRole role, int userId) {
        this.repository = repository;
        this.communication = communication;
        this.role = Objects.requireNonNull(role);
        this.userId = userId;
    }

    public boolean admin() { return role == RecipientRole.ORGANIZATION; }

    private void requireAdmin() {
        if (!admin()) throw new SecurityException("Administrator access required.");
    }

    private static Event scheduled(Database db, int id) {
        Event event = db.events.get(id);
        if (event == null || event.status() != Event.Status.SCHEDULED)
            throw new IllegalStateException("Select a scheduled event.");
        return event;
    }

    public List<Event> events() {
        return repository.read(db -> List.copyOf(db.events.values()));
    }

    private static int count(Database db, int id) {
        return (int) db.registrations.values().stream().filter(r -> r.eventId() == id).count();
    }

    public int remaining(Event event) {
        return repository.read(db -> event.capacity() - count(db, event.id()));
    }

    // ID zero means a new event. Editing retains the original ID and tickets.
    public Event save(Event input) {
        requireAdmin();
        return repository.update(db -> {
            if (!input.open()) throw new IllegalArgumentException("Choose a future end time.");
            int id = input.id();
            if (id == 0) id = db.nextId++;
            else {
                scheduled(db, id);
                if (input.capacity() < count(db, id))
                    throw new IllegalArgumentException("Capacity is below the registration count.");
            }
            Event saved = new Event(id, input.title(), input.type(), input.location(),
                    input.description(), input.start(), input.end(), input.capacity(), Event.Status.SCHEDULED);
            db.events.put(id, saved);
            return saved;
        });
    }

    public void delete(int id) {
        requireAdmin();
        repository.update(db -> {
            scheduled(db, id);
            boolean linked = db.volunteerTasks.values().stream().anyMatch(t -> Objects.equals(t.getEventId(), id));
            if (linked || count(db, id) > 0)
                throw new IllegalStateException("This event has tasks or tickets. Cancel it instead.");
            db.events.remove(id);
            return null;
        });
    }

    public void complete(int id) {
        requireAdmin();
        repository.update(db -> {
            Event event = scheduled(db, id);
            if (LocalDateTime.now().isBefore(event.start()))
                throw new IllegalStateException("The event has not started yet.");
            return db.events.put(id, event.withStatus(Event.Status.COMPLETED));
        });
    }

    public List<EventRegistration> tickets(int id) {
        return repository.read(db -> db.registrations.values().stream()
                .filter(r -> r.eventId() == id && (admin() || r.belongsTo(role, userId))).toList());
    }

    public List<RecipientContact> attendees() {
        requireAdmin();
        List<RecipientContact> people = new ArrayList<>();
        for (RecipientRole group : List.of(RecipientRole.DONOR, RecipientRole.VOLUNTEER, RecipientRole.BENEFICIARY))
            people.addAll(communication.listRecipients(group));
        return people;
    }

    private RecipientContact contact(RecipientRole group, int id) {
        return communication.listRecipients(group).stream().filter(p -> p.getId() == id)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Account unavailable."));
    }

    public EventRegistration register(int eventId, RecipientRole group, int id) {
        if (!admin() && (group != role || id != userId))
            throw new SecurityException("You can only register yourself.");
        if (group != RecipientRole.DONOR && group != RecipientRole.VOLUNTEER && group != RecipientRole.BENEFICIARY)
            throw new IllegalArgumentException("Select an attendee.");
        return repository.update(db -> {
            Event event = scheduled(db, eventId);
            if (!event.open()) throw new IllegalStateException("Registration has ended.");
            RecipientContact person = contact(group, id);
            if (group == RecipientRole.VOLUNTEER && !db.volunteers.get(id).isActive())
                throw new IllegalStateException("Volunteer account is inactive.");
            for (EventRegistration r : db.registrations.values())
                if (r.eventId() == eventId && r.belongsTo(group, id))
                    throw new IllegalStateException("Already registered.");
            if (count(db, eventId) >= event.capacity()) throw new IllegalStateException("Event is full.");
            EventRegistration ticket = new EventRegistration(db.nextId++, eventId, group, id,
                    person.getName(), LocalDateTime.now(), false);
            db.registrations.put(ticket.id(), ticket);
            return ticket;
        });
    }

    public EventRegistration registerSelf(int eventId) {
        return register(eventId, role, userId);
    }

    public void withdraw(int ticketId) {
        repository.update(db -> {
            EventRegistration r = db.registrations.get(ticketId);
            if (r == null || (!admin() && !r.belongsTo(role, userId)))
                throw new SecurityException("Select your own ticket.");
            if (!scheduled(db, r.eventId()).open() || r.attended())
                throw new IllegalStateException("Cannot withdraw after attendance or event end.");
            return db.registrations.remove(ticketId);
        });
    }

    public void attendance(int ticketId, boolean present) {
        requireAdmin();
        repository.update(db -> {
            EventRegistration r = db.registrations.get(ticketId);
            if (r == null) throw new IllegalArgumentException("Select a ticket.");
            Event event = scheduled(db, r.eventId());
            if (LocalDateTime.now().isBefore(event.start()))
                throw new IllegalStateException("The event has not started yet.");
            return db.registrations.put(ticketId, r.withAttendance(present));
        });
    }

    public String cancel(int id) {
        requireAdmin();
        Event cancelled = repository.update(db -> {
            Event event = scheduled(db, id).withStatus(Event.Status.CANCELLED);
            for (var task : db.volunteerTasks.values()) {
                if (Objects.equals(task.getEventId(), id) && task.getStatus() != TaskStatus.CANCELLED
                        && task.getStatus() != TaskStatus.COMPLETED)
                    throw new IllegalStateException("Cancel task #" + task.getTaskId()
                            + " in Volunteer Management first, so assigned volunteers are notified.");
            }
            db.events.put(id, event);
            return event;
        });
        return "Event cancelled. " + notifyAttendees(cancelled, "Event cancelled");
    }

    public String remind(int id) {
        requireAdmin();
        Event event = repository.read(db -> scheduled(db, id));
        if (!event.open()) throw new IllegalStateException("Event has ended.");
        return notifyAttendees(event, "Event reminder");
    }

    // Send after saving, so a failed message cannot undo a cancellation.
    private String notifyAttendees(Event event, String subject) {
        int sent = 0;
        List<EventRegistration> registrations = tickets(event.id());
        for (EventRegistration r : registrations) {
            try {
                RecipientContact person = contact(r.role(), r.userId());
                ChannelType channel = person.getEmail().isBlank() ? ChannelType.SMS : ChannelType.EMAIL;
                String body = event.title() + " at " + event.location()
                        + " on " + event.start().toString().replace('T', ' ') + ". Ticket " + r.ticket();
                Message message = communication.sendMessage("Event coordinator", person.getName(),
                        person.getContactFor(channel), r.role(), channel, subject, body);
                if (message.getStatus() == MessageStatus.SENT) sent++;
            } catch (RuntimeException error) {
                System.err.println(r.ticket() + ": " + error.getMessage());
            }
        }
        return "Sent: " + sent + "   Failed: " + (registrations.size() - sent);
    }
}
