package volunteer.view;

import ui.FormDialog;
import ui.ListPage;
import volunteer.controller.VolunteerController;
import volunteer.model.AvailabilitySlot;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/** The weekly times when one volunteer can work. */
public final class AvailabilityPage extends ListPage<AvailabilitySlot> {
    private final VolunteerController controller;
    private final int volunteerId;

    public AvailabilityPage(VolunteerController controller, int volunteerId) {
        super("Available times", "Tasks are only given at times when the volunteer is available.",
                "No available times yet. Click \"Add time\" to add one.", "Day", "From", "To");
        this.controller = controller;
        this.volunteerId = volunteerId;
        mainButton("+ Add time", this::add);
        rowButton("Remove", "Remove the selected time", s -> true,
                s -> run("Removed.", () -> controller.removeAvailability(volunteerId, s)));
    }

    @Override protected List<AvailabilitySlot> items() { return controller.getVolunteer(volunteerId).getAvailability(); }
    @Override protected Object id(AvailabilitySlot s) { return s.getSlotId(); }
    @Override protected Object[] row(AvailabilitySlot s) {
        return new Object[]{s.getDay(), s.getStartTime(), s.getEndTime()};
    }

    private void add() {
        FormDialog form = new FormDialog("Add available time").choice("Day", List.of(DayOfWeek.values()))
                .time("From", LocalTime.of(9, 0)).time("To", LocalTime.of(17, 0));
        if (form.show(this, "Add time", () -> controller.addAvailability(volunteerId, form.chosen("Day"),
                form.timeOf("From"), form.timeOf("To"))))
            showSuccess("Added the available time.");
    }
}
