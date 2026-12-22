package volunteer.model;

/** Work is done. Final state: no action is allowed. */
class CompletedState extends AbstractAssignmentState {
    CompletedState(VolunteerAssignment assignment) { super(assignment); }

    // every action is rejected by AbstractAssignmentState

    @Override public AssignmentStatus getStatus() { return AssignmentStatus.COMPLETED; }
}
