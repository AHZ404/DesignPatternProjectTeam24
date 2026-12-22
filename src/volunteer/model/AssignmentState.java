package volunteer.model;

/**
 * State Pattern - State interface.
 * One method for every action that can happen to a VolunteerAssignment (the Context).
 * Each concrete state decides what the action does while the assignment is in that state.
 */
interface AssignmentState {
    void accept();
    void decline();
    void complete();
    void cancel();

    /** The enum value that is saved in database.json for this state. */
    AssignmentStatus getStatus();
}
