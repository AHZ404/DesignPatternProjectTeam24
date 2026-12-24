package volunteer.service;

import database.JsonRepository;
import volunteer.model.Volunteer;
import volunteer.model.VolunteerCertificate;
import volunteer.model.VolunteerHourRecord;
import volunteer.state.VolunteerAssignment;
import volunteer.template.VolunteerTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Reads and saves all volunteer records in the shared database. */
public class VolunteerRepository {
    private final JsonRepository db;

    public VolunteerRepository(JsonRepository db) {
        this.db = Objects.requireNonNull(db);
    }

    public int nextId(String sequence) {
        return db.update(d -> "volunteer".equals(sequence) ? d.nextUserId++ : d.nextId++);
    }

    public void save(Volunteer v) {
        db.update(d -> d.volunteers.put(v.getUserId(), v));
    }

    public Optional<Volunteer> findById(int id) {
        return db.read(d -> Optional.ofNullable(d.volunteers.get(id)));
    }

    public List<Volunteer> findAll() {
        return db.read(d -> new ArrayList<>(d.volunteers.values()));
    }

    public List<event.model.Event> openEvents() {
        return db.read(d -> d.events.values().stream().filter(event.model.Event::open).toList());
    }

    public void saveTask(VolunteerTask t) {
        db.update(d -> d.volunteerTasks.put(t.getTaskId(), t));
    }

    public Optional<VolunteerTask> findTaskById(int id) {
        return db.read(d -> Optional.ofNullable(d.volunteerTasks.get(id)));
    }

    public List<VolunteerTask> findAllTasks() {
        return db.read(d -> new ArrayList<>(d.volunteerTasks.values()));
    }

    public void saveAssignment(VolunteerAssignment a) {
        db.update(d -> d.volunteerAssignments.put(a.getAssignmentId(), a));
    }

    public Optional<VolunteerAssignment> findAssignmentById(int id) {
        return db.read(d -> Optional.ofNullable(d.volunteerAssignments.get(id)));
    }

    public List<VolunteerAssignment> findAssignmentsByVolunteer(int volunteerId) {
        return db.read(d -> d.volunteerAssignments.values().stream()
                .filter(a -> a.getVolunteerId() == volunteerId).collect(Collectors.toList()));
    }

    public List<VolunteerAssignment> findAssignmentsByTask(int taskId) {
        return db.read(d -> d.volunteerAssignments.values().stream()
                .filter(a -> a.getTaskId() == taskId).collect(Collectors.toList()));
    }

    public List<VolunteerAssignment> findAllAssignments() {
        return db.read(d -> new ArrayList<>(d.volunteerAssignments.values()));
    }

    public boolean isQueued(int recordId) {
        return db.read(d -> d.pendingDecisions.stream().anyMatch(request -> request.ids.contains(recordId)));
    }

    public void saveApproval(VolunteerHourRecord record, Volunteer volunteer) {
        db.update(d -> {
            d.volunteerHours.put(record.getRecordId(), record);
            d.volunteers.put(volunteer.getUserId(), volunteer);
            return null;
        });
    }

    public void saveHourRecord(VolunteerHourRecord r) {
        db.update(d -> d.volunteerHours.put(r.getRecordId(), r));
    }

    public Optional<VolunteerHourRecord> findHourRecordById(int id) {
        return db.read(d -> Optional.ofNullable(d.volunteerHours.get(id)));
    }

    public List<VolunteerHourRecord> findHourRecordsByVolunteer(int volunteerId) {
        return db.read(d -> d.volunteerHours.values().stream()
                .filter(r -> r.getVolunteerId() == volunteerId).collect(Collectors.toList()));
    }

    public List<VolunteerHourRecord> findAllHourRecords() {
        return db.read(d -> new ArrayList<>(d.volunteerHours.values()));
    }

    public void saveCertificate(VolunteerCertificate c) {
        db.update(d -> d.volunteerCertificates.put(c.getCertificateId(), c));
    }

    public List<VolunteerCertificate> findCertificatesByVolunteer(int volunteerId) {
        return db.read(d -> d.volunteerCertificates.values().stream()
                .filter(c -> c.getVolunteerId() == volunteerId).collect(Collectors.toList()));
    }
}
