package volunteer.model;

/** Assignment has been offered to the volunteer and is waiting for an answer. */
class PendingState extends AbstractAssignmentState {
    PendingState(VolunteerAssignment assignment) { super(assignment); }

    @Override public void accept()  { assignment.setState(assignment.getAcceptedState()); }
    @Override public void decline() { assignment.setState(assignment.getDeclinedState()); }
    @Override public void cancel()  { assignment.setState(assignment.getCancelledState()); }

    @Override public AssignmentStatus getStatus() { return AssignmentStatus.PENDING; }
}
