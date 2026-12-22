package volunteer.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;

import java.io.Serializable;

import java.time.LocalDateTime;

@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY,
        getterVisibility = JsonAutoDetect.Visibility.NONE,
        isGetterVisibility = JsonAutoDetect.Visibility.NONE,
        setterVisibility = JsonAutoDetect.Visibility.NONE)
public class VolunteerAssignment implements Serializable {
    private static final long serialVersionUID = 1L;

    private int assignmentId;
    private int volunteerId;
    private int taskId;
    private String role;
    private AssignmentStatus status = AssignmentStatus.PENDING;
    private LocalDateTime assignedAt = LocalDateTime.now();
    private int assignedById;

    // State objects are not saved to JSON (transient); only the 'status' enum above is.
    private transient final AssignmentState pendingState   = new PendingState(this);
    private transient final AssignmentState acceptedState  = new AcceptedState(this);
    private transient final AssignmentState declinedState  = new DeclinedState(this);
    private transient final AssignmentState completedState = new CompletedState(this);
    private transient final AssignmentState cancelledState = new CancelledState(this);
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

    // ---- State Pattern: the actions are delegated to the current state object ----

    public void accept()   { state().accept(); }
    public void decline()  { state().decline(); }
    public void complete() { state().complete(); }
    public void cancel()   { state().cancel(); }

    /** Called by the state objects to move this assignment to another state. */
    void setState(AssignmentState newState) {
        this.state = newState;
        this.status = newState.getStatus();   // keep the saved enum in sync
    }

    /**
     * Returns the current state object. The enum in {@code status} is what is saved to
     * database.json, so after loading (or whenever the two differ) the matching state
     * object is looked up again from it.
     */
    private AssignmentState state() {
        if (state == null || state.getStatus() != status) {
            state = stateFor(status);
        }
        return state;
    }

    private AssignmentState stateFor(AssignmentStatus s) {
        switch (s) {
            case ACCEPTED:  return acceptedState;
            case DECLINED:  return declinedState;
            case COMPLETED: return completedState;
            case CANCELLED: return cancelledState;
            default:        return pendingState;
        }
    }

    AssignmentState getPendingState()   { return pendingState; }
    AssignmentState getAcceptedState()  { return acceptedState; }
    AssignmentState getDeclinedState()  { return declinedState; }
    AssignmentState getCompletedState() { return completedState; }
    AssignmentState getCancelledState() { return cancelledState; }

    public int getAssignmentId() { return assignmentId; }
    public int getVolunteerId() { return volunteerId; }
    public int getTaskId() { return taskId; }
    public String getRole() { return role; }
    public AssignmentStatus getStatus() { return status; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public int getAssignedById() { return assignedById; }
}
