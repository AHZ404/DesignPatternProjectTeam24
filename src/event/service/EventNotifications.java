package event.service;

import communication.model.*;
import communication.service.CommunicationService;
import database.JsonRepository;
import event.model.Event;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

// Observer for saved event edits. Sending a message does not trigger another event edit.
final class EventNotifications implements PropertyChangeListener {
    private final JsonRepository repository;
    private final CommunicationService communication;

    EventNotifications(JsonRepository repository, CommunicationService communication) {
        this.repository = repository;
        this.communication = communication;
    }

    @Override public void propertyChange(PropertyChangeEvent change) {
        send((Event) change.getNewValue(), "Event updated");
    }

    // One entry per account, even if the same person has a ticket and several tasks.
    private Map<String, String> recipients(int eventId) {
        return repository.read(db -> {
            Map<String, String> people = new LinkedHashMap<>();
            for (var ticket : db.registrations.values()) {
                if (ticket.eventId() == eventId)
                    people.put(ticket.role().accountKey(ticket.userId()), "Ticket " + ticket.ticket());
            }
            for (var assignment : db.volunteerAssignments.values()) {
                var task = db.volunteerTasks.get(assignment.getTaskId());
                if (task != null && Integer.valueOf(eventId).equals(task.getEventId())
                        && assignment.getStatus().isActive())
                    people.putIfAbsent(RecipientRole.VOLUNTEER.accountKey(assignment.getVolunteerId()), "Assigned volunteer");
            }
            return people;
        });
    }

    String send(Event event, String subject) {
        Map<String, String> people = recipients(event.id());
        DateTimeFormatter time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        String details = event.title() + " at " + event.location() + ", " + time.format(event.start())
                + " to " + time.format(event.end())
                + ". " + event.type() + ", capacity " + event.capacity() + ". " + event.description();
        int sent = 0;
        for (RecipientRole group : new RecipientRole[]{RecipientRole.DONOR, RecipientRole.VOLUNTEER, RecipientRole.BENEFICIARY}) {
            for (RecipientContact person : communication.listRecipients(group)) {
                String key = group.accountKey(person.getId());
                String reason = people.get(key);
                if (reason == null) continue;
                ChannelType channel = person.getEmail().isBlank() ? ChannelType.SMS : ChannelType.EMAIL;
                try {
                    Message message = communication.sendMessage("Event coordinator", person.getName(),
                            person.getContactFor(channel), group, channel, subject, reason + ". " + details, key);
                    if (message.getStatus() == MessageStatus.SENT) sent++;
                } catch (RuntimeException error) {
                    System.err.println("Event #" + event.id() + ": " + error.getMessage());
                }
            }
        }
        return "Sent: " + sent + "   Failed: " + (people.size() - sent);
    }
}
