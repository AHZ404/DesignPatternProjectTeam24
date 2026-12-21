package volunteer.command;

import user.model.User;
import volunteer.service.VolunteerService;
import volunteer.model.ApprovalStatus;

public final class ApproveHoursCommand implements Command {
    //Encapsulation
    private final VolunteerService service;
    private final int recordId;
    private final User actor;
    private double previousHours;
// Refrence for the Volunteer service to implement the task
    public ApproveHoursCommand(VolunteerService service, int recordId, User actor) {
        this.service = service;
        this.recordId = recordId;
        this.actor = actor;
    }

    @Override
    public void execute() {
        previousHours = service.approveHours(recordId, actor);
    }

    @Override
    public void undo() {
        service.undoDecision(recordId, actor, ApprovalStatus.APPROVED, previousHours);
    }

    @Override
    public String description() {
        return actor.getName() + " • Approve • Hour record #" + recordId;
    }
}
