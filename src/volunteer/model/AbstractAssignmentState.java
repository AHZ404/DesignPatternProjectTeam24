package volunteer.model;

/**
 * State Pattern - shared base class for the concrete states.
 * Every action is "not allowed" by default; a concrete state overrides only
 * the actions that are valid in that state (and performs the transition).
 */
abstract class AbstractAssignmentState implements AssignmentState {
    protected final VolunteerAssignment assignment;

    protected AbstractAssignmentState(VolunteerAssignment assignment) {
        this.assignment = assignment;
    }

    @Override
    public void accept() {
        throw notAllowed("accept");
    }

    @Override
    public void decline() {
        throw notAllowed("decline");
    }

    @Override
    public void complete() {
        throw notAllowed("complete");
    }

    @Override
    public void cancel() {
        throw new IllegalStateException(
                "Only pending or accepted assignments can be cancelled (current: " + getStatus() + ").");
    }

    private IllegalStateException notAllowed(String action) {
        return new IllegalStateException("Cannot " + action + " an assignment that is " + getStatus() + ".");
    }
}
