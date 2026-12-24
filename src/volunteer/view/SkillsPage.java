package volunteer.view;

import ui.FormDialog;
import ui.ListPage;
import volunteer.controller.VolunteerController;
import volunteer.model.Skill;
import volunteer.model.SkillLevel;

import java.util.List;

/** The skills of one volunteer. */
public final class SkillsPage extends ListPage<Skill> {
    private final VolunteerController controller;
    private final int volunteerId;

    public SkillsPage(VolunteerController controller, int volunteerId) {
        super("Skills", "Some tasks can only be given to volunteers with a certain skill.",
                "No skills yet. Click \"Add skill\" to add one.", "Skill", "Level", "Certified");
        this.controller = controller;
        this.volunteerId = volunteerId;
        mainButton("+ Add skill", this::add);
        rowButton("Remove", "Remove the selected skill", s -> true,
                s -> run("Removed " + s.getName() + ".", () -> controller.removeSkill(volunteerId, s)));
    }

    @Override protected List<Skill> items() { return controller.getVolunteer(volunteerId).getSkills(); }
    @Override protected Object id(Skill s) { return s.getSkillId(); }
    @Override protected Object[] row(Skill s) {
        return new Object[]{s.getName(), s.getLevel(), s.isCertified() ? "Yes" : "No"};
    }

    private void add() {
        FormDialog form = new FormDialog("Add skill").text("Skill", "")
                .choice("Level", List.of(SkillLevel.values())).check("Has a certificate");
        if (form.show(this, "Add skill", () -> controller.addSkill(volunteerId, form.required("Skill"),
                form.chosen("Level"), form.checked("Has a certificate"))))
            showSuccess("Added " + form.get("Skill") + ".");
    }
}
