package volunteer.state;

/**
 * DESIGN PATTERN: State (State). One method for each action on an assignment.
 * Every action is refused by default; each concrete state overrides only the actions it allows.
 */
abstract class AssignmentState {
    protected final VolunteerAssignment assignment;

    protected AssignmentState(VolunteerAssignment assignment) { this.assignment = assignment; }

    /** The value saved in database.json for this state. */
    abstract AssignmentStatus getStatus();

    void accept()   { throw notAllowed("accept"); }
    void decline()  { throw notAllowed("decline"); }
    void complete() { throw notAllowed("complete"); }
    void cancel()   { throw notAllowed("cancel"); }

    private IllegalStateException notAllowed(String action) {
        return new IllegalStateException("Cannot " + action + " an assignment that is " + getStatus() + ".");
    }
}
