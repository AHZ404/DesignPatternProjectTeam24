package volunteer.state;

/** DESIGN PATTERN: State (Concrete State). Final state: every action is refused by AssignmentState. */
class CancelledState extends AssignmentState {
    CancelledState(VolunteerAssignment assignment) { super(assignment); }

    @Override AssignmentStatus getStatus() { return AssignmentStatus.CANCELLED; }
}
