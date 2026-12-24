package volunteer.state;

/** DESIGN PATTERN: State (Concrete State). Accepted by the volunteer: can be completed or cancelled. */
class AcceptedState extends AssignmentState {
    AcceptedState(VolunteerAssignment assignment) { super(assignment); }

    @Override AssignmentStatus getStatus() { return AssignmentStatus.ACCEPTED; }

    @Override void complete() { assignment.setState(new CompletedState(assignment)); }
    @Override void cancel()   { assignment.setState(new CancelledState(assignment)); }
}
