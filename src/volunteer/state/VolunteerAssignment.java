package volunteer.state;

import java.io.Serializable;
import java.time.LocalDateTime;

/** DESIGN PATTERN: State (Context). A volunteer's place on a task; its behaviour depends on its current state. */
public class VolunteerAssignment implements Serializable {
    private static final long serialVersionUID = 1L;

    private int assignmentId;
    private int volunteerId;
    private int taskId;
    private String role;
    private AssignmentStatus status = AssignmentStatus.PENDING;
    private LocalDateTime assignedAt = LocalDateTime.now();
    private int assignedById;

    // Not saved to database.json. It is created again from 'status' after loading.
    private transient AssignmentState state;

    private VolunteerAssignment() {
    }

    public VolunteerAssignment(int assignmentId, int volunteerId, int taskId, String role, int assignedById) {
        this.assignmentId = assignmentId;
        this.volunteerId = volunteerId;
        this.taskId = taskId;
        this.role = (role == null || role.isBlank()) ? "Volunteer" : role.trim();
        this.assignedById = assignedById;
    }

    // Each action is passed to the current state object, which decides what happens.
    public void accept()   { state().accept(); }
    public void decline()  { state().decline(); }
    public void complete() { state().complete(); }
    public void cancel()   { state().cancel(); }

    /** Called by the state objects to move this assignment to its next state. */
    void setState(AssignmentState next) {
        state = next;
        status = next.getStatus();
    }

    private AssignmentState state() {
        if (state == null) {
            state = switch (status) {
                case PENDING   -> new PendingState(this);
                case ACCEPTED  -> new AcceptedState(this);
                case DECLINED  -> new DeclinedState(this);
                case COMPLETED -> new CompletedState(this);
                case CANCELLED -> new CancelledState(this);
            };
        }
        return state;
    }

    public int getAssignmentId() { return assignmentId; }
    public int getVolunteerId() { return volunteerId; }
    public int getTaskId() { return taskId; }
    public String getRole() { return role; }
    public AssignmentStatus getStatus() { return status; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public int getAssignedById() { return assignedById; }
}
