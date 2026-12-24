package volunteer.view;

import ui.FormDialog;
import ui.ListPage;
import ui.Theme;
import volunteer.controller.VolunteerController;
import volunteer.model.Volunteer;
import volunteer.model.VolunteerStatus;

import javax.swing.JTabbedPane;
import java.awt.Component;
import java.util.List;
import java.util.stream.Collectors;

/** Admin screen: the list of volunteers. */
public final class VolunteersPage extends ListPage<Volunteer> {
    private final VolunteerController controller;

    public VolunteersPage(VolunteerController controller) {
        super("Volunteers", "Volunteers need skills and available times before they can be assigned to a task.",
                "No volunteers yet. Click \"Add volunteer\" to add the first one.",
                "Name", "Email", "Phone", "Skills", "Available", "Approved hours", "Status");
        this.controller = controller;

        mainButton("+ Add volunteer", this::add);
        rowButton("Edit", "Change the selected volunteer's details", v -> true, v -> {
            if (edit(this, controller, v)) showSuccess("Saved the changes to " + v.getName() + ".");
        });
        rowButton("Skills and availability", "Add or remove skills and available times", v -> true, this::openSkills);
        rowButton("Deactivate", "Stop giving tasks to an active volunteer", Volunteer::isActive, v -> {
            if (confirm("Deactivate " + v.getName() + "? They will not be able to log in or get new tasks."))
                run("Deactivated " + v.getName() + ".", () -> controller.deactivate(v.getUserId()));
        });
        rowButton("Activate", "Allow an inactive volunteer to work again", v -> v.getStatus() == VolunteerStatus.INACTIVE,
                v -> run("Activated " + v.getName() + ".", () -> controller.activate(v.getUserId())));
    }

    @Override protected List<Volunteer> items() { return controller.getVolunteers(); }
    @Override protected Object id(Volunteer v) { return v.getUserId(); }
    @Override protected Object[] row(Volunteer v) {
        return new Object[]{v.getName(), v.getEmail(), v.getPhone(),
                v.getSkills().stream().map(s -> s.getName()).collect(Collectors.joining(", ")),
                v.getAvailability().stream().map(a -> Theme.display(a.getDay()) + " " + a.getStartTime() + "-" + a.getEndTime()).distinct().collect(Collectors.joining(", ")),
                v.getApprovedHours(), v.getStatus()};
    }

    private void add() {
        FormDialog form = form("Add volunteer", "", "", "", "");
        if (form.show(this, "Add volunteer", () -> controller.register(form.required("Name"), form.required("Email"),
                form.get("Phone"), form.list("Preferred work (separate with commas)"))))
            showSuccess("Added " + form.get("Name") + ". Next, add their skills and available times.");
    }

    private void openSkills(Volunteer v) {
        SkillsPage skills = new SkillsPage(controller, v.getUserId());
        AvailabilityPage availability = new AvailabilityPage(controller, v.getUserId());
        skills.refresh();
        availability.refresh();
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Skills", skills);
        tabs.addTab("Available times", availability);
        showDialog(v.getName(), tabs);
    }

    /** Also used by the volunteer's own profile screen. */
    public static boolean edit(Component parent, VolunteerController controller, Volunteer v) {
        FormDialog form = form("Edit " + v.getName(), v.getName(), v.getEmail(), v.getPhone(),
                String.join(", ", v.getPreferences()));
        return form.show(parent, "Save changes", () -> controller.updateProfile(v.getUserId(), form.required("Name"),
                form.required("Email"), form.get("Phone"), form.list("Preferred work (separate with commas)")));
    }

    private static FormDialog form(String title, String name, String email, String phone, String preferences) {
        return new FormDialog(title).text("Name", name).text("Email", email).text("Phone", phone)
                .text("Preferred work (separate with commas)", preferences);
    }
}
