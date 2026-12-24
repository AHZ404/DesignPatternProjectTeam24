package volunteer.view;

import event.model.Event;
import ui.FormDialog;
import ui.ListPage;
import volunteer.controller.VolunteerController;
import volunteer.model.Volunteer;
import volunteer.template.TaskStatus;
import volunteer.template.TaskType;
import volunteer.template.VolunteerTask;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Admin screen: create tasks, give them to volunteers, then start and finish them. */
public final class TasksPage extends ListPage<VolunteerTask> {
    private static final String NO_EVENT = "No event";
    private final VolunteerController controller;

    public TasksPage(VolunteerController controller) {
        super("Tasks", "Create a task, assign volunteers, start it, then finish it.",
                "No tasks yet. Click \"Add task\" to create the first one.",
                "Task", "Type", "Starts", "Ends", "Skills needed", "Details", "Volunteers", "Status");
        this.controller = controller;

        mainButton("+ Add task", this::add);
        rowButton("Assign volunteer", "Only for open tasks", t -> t.getStatus() == TaskStatus.OPEN, this::assign);
        rowButton("Start", "Only for tasks that have not started", TasksPage::notStarted, t -> {
            String report = controller.startTask(t.getTaskId()); // Template Method
            showSuccess(t.getTitle() + " is now in progress.");
            showText("Start report", report);
        });
        rowButton("Finish", "Only for tasks in progress", t -> t.getStatus() == TaskStatus.IN_PROGRESS,
                t -> run(t.getTitle() + " is completed.", () -> controller.finishTask(t.getTaskId())));
        rowButton("Cancel task", "Not possible for completed tasks",
                t -> notStarted(t) || t.getStatus() == TaskStatus.IN_PROGRESS, t -> {
            if (confirm("Cancel the task " + t.getTitle() + "? Its volunteers will be notified."))
                run("Cancelled " + t.getTitle() + ".", () -> controller.cancelTask(t.getTaskId()));
        });
    }

    private static boolean notStarted(VolunteerTask t) {
        return t.getStatus() == TaskStatus.OPEN || t.getStatus() == TaskStatus.FULL;
    }

    @Override protected List<VolunteerTask> items() { return controller.getTasks(); }
    @Override protected Object id(VolunteerTask t) { return t.getTaskId(); }
    @Override protected Object[] row(VolunteerTask t) {
        return new Object[]{t.getTitle(), t.getType(), t.getStartTime(), t.getEndTime(),
                String.join(", ", t.getRequiredSkills()), t.getTypeDetails(),
                t.getActiveAssignments() + " of " + t.getMaxVolunteers(), t.getStatus()};
    }

    private void add() {
        List<Object> events = new ArrayList<>(List.of(NO_EVENT));
        events.addAll(controller.openEvents());
        FormDialog form = new FormDialog("Add task")
                .choice("Type", List.of(TaskType.values())).text("Title", "")
                .date("Date", LocalDate.now().plusDays(7))
                .time("From", LocalTime.of(10, 0)).time("To", LocalTime.of(13, 0))
                .text("Target amount (EGP)", "0")
                .text("Topic", "").text("Materials (separate with commas)", "")
                .text("Area", "").text("Community group", "")
                .text("Location", "").text("Volunteers needed", "1")
                .text("Skills needed (separate with commas)", "")
                .choice("Part of event", events).text("Description", "");
        form.showWhen("Target amount (EGP)", "Type", TaskType.FUNDRAISER)
                .showWhen("Topic", "Type", TaskType.WORKSHOP)
                .showWhen("Materials (separate with commas)", "Type", TaskType.WORKSHOP)
                .showWhen("Area", "Type", TaskType.OUTREACH)
                .showWhen("Community group", "Type", TaskType.OUTREACH);
        if (form.show(this, "Add task", () -> save(form)))
            showSuccess("Added " + form.get("Title") + ". Select it to assign volunteers.");
    }

    private void save(FormDialog form) {
        String title = form.required("Title");
        LocalDateTime start = form.dateOf("Date").atTime(form.timeOf("From"));
        LocalDateTime end = form.dateOf("Date").atTime(form.timeOf("To"));
        int places = form.number("Volunteers needed");
        TaskType type = form.chosen("Type");
        VolunteerTask task = switch (type) {
            case FUNDRAISER -> controller.createFundraiser(title, start, end, form.decimal("Target amount (EGP)"));
            case WORKSHOP -> controller.createWorkshop(title, start, end, form.required("Topic"),
                    form.list("Materials (separate with commas)"));
            case OUTREACH -> controller.createOutreach(title, start, end, form.required("Area"),
                    form.required("Community group"));
        };
        task.setLocation(form.get("Location"));
        task.setDescription(form.get("Description"));
        task.setMaxVolunteers(places);
        task.setRequiredSkills(form.list("Skills needed (separate with commas)"));
        if (form.chosen("Part of event") instanceof Event event) task.setEventId(event.id());
        controller.saveTask(task);
    }

    private void assign(VolunteerTask task) {
        List<Volunteer> suitable = controller.suitableVolunteers(task.getTaskId());
        if (suitable.isEmpty())
            throw new IllegalStateException("No volunteer can take this task:\n" + controller.whyNotSuitable(task.getTaskId()));
        FormDialog form = new FormDialog("Assign a volunteer to " + task.getTitle())
                .choice("Suitable volunteers", suitable).text("Role", "Volunteer");
        boolean saved = form.show(this, "Assign", () -> {
            Volunteer volunteer = form.chosen("Suitable volunteers");
            controller.assign(volunteer.getUserId(), task.getTaskId(), form.get("Role"));
        });
        if (saved) showSuccess("Assigned. The volunteer was notified and can now accept or decline.");
    }
}
