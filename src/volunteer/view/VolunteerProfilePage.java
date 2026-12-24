package volunteer.view;

import ui.ProfilePage;
import volunteer.controller.VolunteerController;
import volunteer.model.Volunteer;

import java.util.LinkedHashMap;
import java.util.Map;

/** The volunteer's own account. */
public final class VolunteerProfilePage extends ProfilePage {
    private final VolunteerController controller;
    private final int volunteerId;

    public VolunteerProfilePage(VolunteerController controller, int volunteerId) {
        super("Your volunteer account.");
        this.controller = controller;
        this.volunteerId = volunteerId;
        mainButton("Edit profile", () -> {
            if (VolunteersPage.edit(this, controller, controller.getVolunteer(volunteerId))) showSuccess("Profile saved.");
        });
    }

    @Override
    protected Map<String, String> details() {
        Volunteer me = controller.getVolunteer(volunteerId);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Name", me.getName());
        details.put("Email", me.getEmail());
        details.put("Phone", me.getPhone());
        details.put("Preferred work", String.join(", ", me.getPreferences()));
        details.put("Approved hours", String.valueOf(me.getApprovedHours()));
        return details;
    }
}
