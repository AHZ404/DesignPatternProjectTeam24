package volunteer.state;

/** DESIGN PATTERN: State (Concrete State). Waiting for the volunteer's answer: can be accepted, declined or cancelled. */
class PendingState extends AssignmentState {
    PendingState(VolunteerAssignment assignment) { super(assignment); }

    @Override AssignmentStatus getStatus() { return AssignmentStatus.PENDING; }

    @Override void accept()  { assignment.setState(new AcceptedState(assignment)); }
    @Override void decline() { assignment.setState(new DeclinedState(assignment)); }
    @Override void cancel()  { assignment.setState(new CancelledState(assignment)); }
}
