package volunteer.model;

/** Assignment was cancelled. Final state: no action is allowed. */
class CancelledState extends AbstractAssignmentState {
    CancelledState(VolunteerAssignment assignment) { super(assignment); }

    // every action is rejected by AbstractAssignmentState

    @Override public AssignmentStatus getStatus() { return AssignmentStatus.CANCELLED; }
}
