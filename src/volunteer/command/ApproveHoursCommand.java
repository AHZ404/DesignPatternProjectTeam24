package volunteer.command;

import user.model.User;
import volunteer.model.ApprovalStatus;
import volunteer.service.VolunteerService;

/** DESIGN PATTERN: Command (Concrete Command). Approves one hour record. The receiver is VolunteerService. */
public final class ApproveHoursCommand implements Command {
    private final VolunteerService receiver;
    private final int recordId;
    private final User actor;
    private double previousHours; // remembered so undo() can restore it

    public ApproveHoursCommand(VolunteerService receiver, int recordId, User actor) {
        this.receiver = receiver;
        this.recordId = recordId;
        this.actor = actor;
    }

    @Override
    public void execute() {
        previousHours = receiver.approveHours(recordId, actor);
    }

    @Override
    public void undo() {
        receiver.undoDecision(recordId, actor, ApprovalStatus.APPROVED, previousHours);
    }

    @Override
    public String description() {
        return actor.getName() + " • Approve • Hour record #" + recordId;
    }
}
