package volunteer.view;

import ui.FormDialog;
import ui.ListPage;
import volunteer.controller.VolunteerController;
import volunteer.state.AssignmentStatus;
import volunteer.state.VolunteerAssignment;
import volunteer.template.TaskStatus;
import volunteer.template.VolunteerTask;

import java.util.List;

/** Who works on which task. The buttons follow the State pattern: each one is enabled only in the right state. */
public final class AssignmentsPage extends ListPage<VolunteerAssignment> {
    private final VolunteerController controller;
    private final Integer me; // null for the admin, otherwise the signed-in volunteer

    public AssignmentsPage(VolunteerController controller, Integer me) {
        super(me == null ? "Assignments" : "My assignments",
                me == null ? "The volunteer accepts or declines first. After the work is done, mark it as completed."
                           : "Accept or decline new tasks, then log the hours you worked.",
                me == null ? "No assignments yet. Use \"Assign volunteer\" on the Tasks screen."
                           : "You have no assignments yet. The organization will assign you to a task.",
                "Volunteer", "Task", "Starts", "Role", "Assignment", "Task status");
        this.controller = controller;
        this.me = me;

        if (me != null) {
            rowButton("Accept", "Only for pending assignments", a -> a.getStatus() == AssignmentStatus.PENDING,
                    a -> run("Accepted. Thank you!", () -> controller.accept(a.getAssignmentId())));
            rowButton("Decline", "Only for pending assignments", a -> a.getStatus() == AssignmentStatus.PENDING,
                    a -> run("Declined.", () -> controller.decline(a.getAssignmentId())));
        } else {
            rowButton("Mark as completed", "Accept the assignment and start its task first",
                    a -> a.getStatus() == AssignmentStatus.ACCEPTED && taskStatus(a) == TaskStatus.IN_PROGRESS,
                    a -> run("The assignment is completed.", () -> controller.complete(a.getAssignmentId())));
            rowButton("Cancel assignment", "Only for pending or accepted assignments", a -> a.getStatus().isActive(), a -> {
                if (confirm("Cancel this assignment?"))
                    run("The assignment is cancelled.", () -> controller.cancelAssignment(a.getAssignmentId()));
            });
        }
        rowButton("Log hours", "Start the task first", a ->
                (a.getStatus() == AssignmentStatus.ACCEPTED || a.getStatus() == AssignmentStatus.COMPLETED)
                && (taskStatus(a) == TaskStatus.IN_PROGRESS || taskStatus(a) == TaskStatus.COMPLETED), this::logHours);
    }

    private TaskStatus taskStatus(VolunteerAssignment a) {
        return controller.getTask(a.getTaskId()).getStatus();
    }

    @Override protected List<VolunteerAssignment> items() {
        return controller.getAssignments().stream().filter(a -> me == null || a.getVolunteerId() == me).toList();
    }
    @Override protected Object id(VolunteerAssignment a) { return a.getAssignmentId(); }
    @Override protected Object[] row(VolunteerAssignment a) {
        VolunteerTask task = controller.getTask(a.getTaskId());
        return new Object[]{controller.getVolunteer(a.getVolunteerId()).getName(), task.getTitle(),
                task.getStartTime(), a.getRole(), a.getStatus(), task.getStatus()};
    }

    private void logHours(VolunteerAssignment a) {
        FormDialog form = new FormDialog("Log hours for " + controller.getTask(a.getTaskId()).getTitle())
                .date("Date", controller.getTask(a.getTaskId()).getStartTime().toLocalDate()).text("Hours", "1");
        if (form.show(this, "Log hours", () -> controller.logHours(a.getAssignmentId(), form.dateOf("Date"), form.decimal("Hours"))))
            showSuccess("Hours logged. They count after an admin approves them.");
    }
}
