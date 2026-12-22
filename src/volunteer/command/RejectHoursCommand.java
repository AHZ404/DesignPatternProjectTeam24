package volunteer.command;

import user.model.User;
import volunteer.service.VolunteerService;
import volunteer.model.ApprovalStatus;

public final class RejectHoursCommand implements Command {
    private final VolunteerService service;
    private final int recordId;
    private final User actor;
    private double previousHours;

    public RejectHoursCommand(VolunteerService service, int recordId, User actor) {
        this.service = service;
        this.recordId = recordId;
        this.actor = actor;
    }

    @Override
    public void execute() {
        previousHours = service.rejectHours(recordId, actor);
    }

    @Override
    public void undo() {
        service.undoDecision(recordId, actor, ApprovalStatus.REJECTED, previousHours);
    }

    @Override
    public String description() {
        return actor.getName() + " • Reject • Hour record #" + recordId;
    }
}
