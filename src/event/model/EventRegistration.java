package event.model;

import communication.model.RecipientRole;

import java.time.LocalDateTime;

public record EventRegistration(int id, int eventId, RecipientRole role, int userId,
                                String name, LocalDateTime registeredAt, boolean attended) {
    public String ticket() { return "EVT-" + eventId + "-REG-" + id; }

    public boolean belongsTo(RecipientRole accountRole, int accountId) {
        return role == accountRole && userId == accountId;
    }

    public EventRegistration withAttendance(boolean present) {
        return new EventRegistration(id, eventId, role, userId, name, registeredAt, present);
    }
}
