package event.model;

import java.time.LocalDateTime;

public record Event(int id, String title, String type, String location, String description,
                    LocalDateTime start, LocalDateTime end, int capacity, Status status) {
    public enum Status { SCHEDULED, CANCELLED, COMPLETED }

    public Event {
        if (title.isBlank() || type.isBlank() || location.isBlank())
            throw new IllegalArgumentException("Enter a title, type and location.");
        if (capacity < 1) throw new IllegalArgumentException("Capacity must be positive.");
        if (!end.isAfter(start)) throw new IllegalArgumentException("End must be after start.");
    }

    public boolean open() {
        return status == Status.SCHEDULED && LocalDateTime.now().isBefore(end);
    }

    public Event withStatus(Status next) {
        return new Event(id, title, type, location, description, start, end, capacity, next);
    }

    @Override public String toString() { return "#" + id + " " + title; }
}
