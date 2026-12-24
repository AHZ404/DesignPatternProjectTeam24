package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import beneficiary.model.NeedAssessment;
import ui.FormDialog;
import ui.ListPage;

import java.util.List;

/** What each beneficiary needs. The admin sees all of them; a beneficiary sees only their own. */
public final class NeedsPage extends ListPage<NeedAssessment> {
    private final BeneficiaryController controller;
    private final Integer me; // null for the admin, otherwise the signed-in beneficiary

    public NeedsPage(BeneficiaryController controller, Integer me) {
        super(me == null ? "Needs" : "My needs", "A description of what is needed, used to plan the help.",
                "No needs recorded yet. Click \"Record needs\" to add them.",
                "Beneficiary", "Items needed", "Services needed", "Notes", "Date");
        this.controller = controller;
        this.me = me;
        mainButton("+ Record needs", this::add);
    }

    @Override protected List<NeedAssessment> items() {
        return controller.listNeeds().stream().filter(n -> me == null || n.getBeneficiaryId() == me).toList();
    }
    @Override protected Object id(NeedAssessment n) { return n.getId(); }
    @Override protected Object[] row(NeedAssessment n) {
        return new Object[]{controller.beneficiaryName(n.getBeneficiaryId()), n.getResourceNeeds(),
                n.getServiceNeeds(), n.getNotes(), n.getCreatedAt()};
    }

    private void add() {
        FormDialog form = new FormDialog("Record needs")
                .choice("Beneficiary", BeneficiaryChoice.options(controller, me))
                .text("Items needed", "").text("Services needed", "").text("Notes", "");
        boolean saved = form.show(this, "Save", () -> {
            if (form.get("Items needed").isEmpty() && form.get("Services needed").isEmpty())
                throw new IllegalArgumentException("Fill in the items or the services that are needed.");
            Beneficiary b = form.chosen("Beneficiary");
            controller.addNeeds(b.getId(), form.get("Items needed"), form.get("Services needed"), form.get("Notes"));
        });
        if (saved) showSuccess("Needs recorded.");
    }
}
