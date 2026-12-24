package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import beneficiary.model.ImpactRecord;
import ui.FormDialog;
import ui.ListPage;

import java.util.List;

/** Admin screen: the results of the help. */
public final class ImpactPage extends ListPage<ImpactRecord> {
    private final BeneficiaryController controller;

    public ImpactPage(BeneficiaryController controller) {
        super("Impact", "How the help changed the lives of the beneficiaries.",
                "No results recorded yet. Click \"Record result\" to add one.",
                "Beneficiary", "Result", "Notes", "Date");
        this.controller = controller;
        mainButton("+ Record result", this::add);
        rowButton("View report", "Show all results of the selected beneficiary", i -> true,
                i -> showText("Impact report", controller.impactSummary(i.getBeneficiaryId())));
    }

    @Override protected List<ImpactRecord> items() { return controller.listImpacts(); }
    @Override protected Object id(ImpactRecord i) { return i.getId(); }
    @Override protected Object[] row(ImpactRecord i) {
        return new Object[]{controller.beneficiaryName(i.getBeneficiaryId()), i.getOutcome(), i.getNotes(), i.getCreatedAt()};
    }

    private void add() {
        FormDialog form = new FormDialog("Record result")
                .choice("Beneficiary", BeneficiaryChoice.options(controller, null))
                .text("Result", "").text("Notes", "");
        boolean saved = form.show(this, "Save", () -> {
            Beneficiary b = form.chosen("Beneficiary");
            controller.recordImpact(b.getId(), form.required("Result"), form.get("Notes"));
        });
        if (saved) showSuccess("Result recorded.");
    }
}
