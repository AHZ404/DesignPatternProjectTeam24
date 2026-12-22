package volunteer.model;

/** Volunteer accepted the assignment; it can now be completed or cancelled. */
class AcceptedState extends AbstractAssignmentState {
    AcceptedState(VolunteerAssignment assignment) { super(assignment); }

    @Override public void complete() { assignment.setState(assignment.getCompletedState()); }
    @Override public void cancel()   { assignment.setState(assignment.getCancelledState()); }

    @Override public AssignmentStatus getStatus() { return AssignmentStatus.ACCEPTED; }
}
