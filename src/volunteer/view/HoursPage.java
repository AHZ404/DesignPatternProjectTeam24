package volunteer.view;

import ui.ListPage;
import volunteer.controller.VolunteerController;
import volunteer.model.ApprovalStatus;
import volunteer.model.VolunteerHourRecord;

import java.util.List;

/** The logged hours. For the admin, every button here runs a command of the Command pattern. */
public final class HoursPage extends ListPage<VolunteerHourRecord> {
    private final VolunteerController controller;
    private final Integer me; // null for the admin, otherwise the signed-in volunteer

    public HoursPage(VolunteerController controller, Integer me) {
        super(me == null ? "Volunteer hours" : "My hours",
                me == null ? "Approve or reject the hours that volunteers logged. Undo is available in this session until a certificate depends on the hours."
                           : "The hours you logged. Only approved hours count.",
                me == null ? "No hours yet. Hours are logged on the Assignments screen."
                           : "No hours yet. Log them on the My assignments screen.",
                "No.", "Volunteer", "Task", "Date", "Hours", "Status");
        this.controller = controller;
        this.me = me;
        if (me == null) addAdminButtons();
    }

    private void addAdminButtons() {
        topButton("Undo", "Undo the last decision", () -> {
            controller.undo();
            showSuccess("The last decision was undone.");
        });
        topButton("Redo", "Do the last undone decision again", () -> {
            controller.redo();
            showSuccess("The decision was done again.");
        });
        topButton("Decision log", "Show every decision that was made", () -> showText("Decision log",
                controller.decisionLog().isEmpty() ? "No decisions yet." : String.join("\n", controller.decisionLog())));
        topButton("Queue", "Show the decisions that wait to be run", this::openQueue);
        topButton("Pinned", "Show the pinned records", this::openPinned);

        allowSelectingSeveralRows();
        String help = "Only for pending hours";
        rowsButton("Approve", help, HoursPage::pending, rows -> {
            controller.approveHours(ids(rows));
            showSuccess("Approved " + rows.size() + " hour record(s).");
        });
        rowsButton("Reject", help, HoursPage::pending, rows -> {
            controller.rejectHours(ids(rows));
            showSuccess("Rejected " + rows.size() + " hour record(s).");
        });
        rowsButton("Queue approval", "Approve later, from the Queue", HoursPage::pending, rows -> queue(rows, true));
        rowsButton("Queue rejection", "Reject later, from the Queue", HoursPage::pending, rows -> queue(rows, false));
        rowsButton("Pin", "Keep these records aside, to approve or reject them together", HoursPage::pending, rows -> {
            controller.pinHours(ids(rows));
            showSuccess("Pinned " + rows.size() + " hour record(s). Click \"Pinned\" to decide on them.");
        });
    }

    private void queue(List<VolunteerHourRecord> rows, boolean approve) {
        controller.queueHours(ids(rows), approve);
        showSuccess("Added to the queue. Click \"Queue\" to run it.");
    }

    private void openQueue() {
        List<String> waiting = controller.queuedDecisions().stream().map(Object::toString).toList();
        switch (ask("Queue", waiting.isEmpty() ? "The queue is empty." : "Waiting, oldest first:\n" + String.join("\n", waiting),
                waiting.isEmpty() ? new String[]{"Close"} : new String[]{"Run next", "Run all", "Discard next", "Close"})) {
            case "Run next" -> run("Ran the next decision.", controller::runNextQueued);
            case "Run all" -> run("Ran all decisions in the queue.", controller::runAllQueued);
            case "Discard next" -> run("Discarded the next decision.", controller::discardNextQueued);
            default -> { }
        }
    }

    private void openPinned() {
        List<Integer> pinned = controller.pinnedHours();
        switch (ask("Pinned", pinned.isEmpty() ? "Nothing is pinned. Select pending hours and click \"Pin\"." : "Pinned hour records: " + pinned,
                pinned.isEmpty() ? new String[]{"Close"} : new String[]{"Approve pinned", "Reject pinned", "Close"})) {
            case "Approve pinned" -> run("Approved the pinned hours.", controller::approvePinned);
            case "Reject pinned" -> run("Rejected the pinned hours.", controller::rejectPinned);
            default -> { }
        }
    }

    private static boolean pending(VolunteerHourRecord h) { return h.getApprovalStatus() == ApprovalStatus.PENDING; }

    private static List<Integer> ids(List<VolunteerHourRecord> rows) {
        return rows.stream().map(VolunteerHourRecord::getRecordId).toList();
    }

    @Override protected List<VolunteerHourRecord> items() {
        return controller.getHourRecords().stream().filter(h -> me == null || h.getVolunteerId() == me).toList();
    }
    @Override protected Object id(VolunteerHourRecord h) { return h.getRecordId(); }
    @Override protected Object[] row(VolunteerHourRecord h) {
        return new Object[]{h.getRecordId(), controller.getVolunteer(h.getVolunteerId()).getName(),
                controller.taskOfAssignment(h.getAssignmentId()).getTitle(), h.getDate(), h.getHours(), h.getApprovalStatus()};
    }
}
