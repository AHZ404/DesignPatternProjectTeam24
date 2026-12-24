package volunteer.state;

/** DESIGN PATTERN: State (Concrete State). Final state: every action is refused by AssignmentState. */
class CompletedState extends AssignmentState {
    CompletedState(VolunteerAssignment assignment) { super(assignment); }

    @Override AssignmentStatus getStatus() { return AssignmentStatus.COMPLETED; }
}
