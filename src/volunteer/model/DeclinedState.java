package volunteer.model;

/** Volunteer declined the assignment. Final state: no action is allowed. */
class DeclinedState extends AbstractAssignmentState {
    DeclinedState(VolunteerAssignment assignment) { super(assignment); }

    // every action is rejected by AbstractAssignmentState

    @Override public AssignmentStatus getStatus() { return AssignmentStatus.DECLINED; }
}
