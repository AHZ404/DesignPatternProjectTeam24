package volunteer.view;

import ui.FormDialog;
import ui.ListPage;
import volunteer.controller.VolunteerController;
import volunteer.model.CertificateType;
import volunteer.model.Volunteer;
import volunteer.model.VolunteerCertificate;

import java.util.List;

/** The certificates of the volunteers. */
public final class CertificatesPage extends ListPage<VolunteerCertificate> {
    private final VolunteerController controller;
    private final Integer me; // null for the admin, otherwise the signed-in volunteer

    public CertificatesPage(VolunteerController controller, Integer me) {
        super(me == null ? "Certificates" : "My certificates",
                "Participation needs one completed task. Hours milestone needs 10 approved hours.",
                me == null ? "No certificates yet. Click \"Issue certificate\" to create one." : "No certificates yet.",
                "No.", "Volunteer", "Type", "Issued", "Completed tasks", "Approved hours");
        this.controller = controller;
        this.me = me;
        if (me == null) mainButton("+ Issue certificate", this::issue);
        rowButton("View certificate", "Show the selected certificate", c -> true, c -> showText("Certificate", c.generate()));
    }

    @Override protected List<VolunteerCertificate> items() {
        return controller.getVolunteers().stream().filter(v -> me == null || v.getUserId() == me)
                .flatMap(v -> controller.getCertificates(v.getUserId()).stream()).toList();
    }
    @Override protected Object id(VolunteerCertificate c) { return c.getCertificateId(); }
    @Override protected Object[] row(VolunteerCertificate c) {
        return new Object[]{c.getCertificateId(), controller.getVolunteer(c.getVolunteerId()).getName(), c.getType(),
                c.getIssueDate(), c.getCompletedTasks(), c.getTotalHours()};
    }

    private void issue() {
        List<Volunteer> volunteers = controller.getVolunteers();
        if (volunteers.isEmpty()) throw new IllegalStateException("Add a volunteer first, on the Volunteers screen.");
        FormDialog form = new FormDialog("Issue certificate")
                .choice("Volunteer", volunteers).choice("Certificate", List.of(CertificateType.values()));
        boolean saved = form.show(this, "Issue", () -> {
            Volunteer volunteer = form.chosen("Volunteer");
            controller.issueCertificate(volunteer.getUserId(), form.chosen("Certificate"));
        });
        if (saved) showSuccess("Certificate issued. Select it to view it.");
    }
}
