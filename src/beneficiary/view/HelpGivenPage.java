package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import beneficiary.model.Resource;
import beneficiary.model.ResourceDistribution;
import beneficiary.model.ServiceRecord;
import ui.FormDialog;
import ui.ListPage;

import java.util.ArrayList;
import java.util.List;

/** Admin screen: one history of all items and services given to beneficiaries. */
public final class HelpGivenPage extends ListPage<HelpGivenPage.Help> {
    /** One line of the history. */
    record Help(int id, String beneficiary, String kind, String what, String quantity, String notes, String date) { }

    private final BeneficiaryController controller;

    public HelpGivenPage(BeneficiaryController controller) {
        super("Help given", "The history of items and services that beneficiaries received.",
                "Nothing has been given yet. Use \"Give help\" on the Requests screen.",
                "Beneficiary", "Type", "What", "Quantity", "Notes", "Date");
        this.controller = controller;
        mainButton("+ Record a service", this::addService);
    }

    @Override protected List<Help> items() {
        List<Help> all = new ArrayList<>();
        for (ResourceDistribution d : controller.listDistributions()) {
            Resource item = controller.getResource(d.getResourceId());
            all.add(new Help(d.getId(), controller.beneficiaryName(d.getBeneficiaryId()), "Item", item.getName(),
                    item.format(d.getQuantity()), d.getNotes(), d.getCreatedAt()));
        }
        for (ServiceRecord s : controller.listServices())
            all.add(new Help(s.getId(), controller.beneficiaryName(s.getBeneficiaryId()), "Service",
                    s.getServiceName(), "", s.getNotes(), s.getCreatedAt()));
        return all;
    }
    @Override protected Object id(Help h) { return h.id(); }
    @Override protected Object[] row(Help h) {
        return new Object[]{h.beneficiary(), h.kind(), h.what(), h.quantity(), h.notes(), h.date()};
    }

    private void addService() {
        FormDialog form = new FormDialog("Record a service")
                .choice("Beneficiary", BeneficiaryChoice.options(controller, null))
                .text("Service given", "").text("Notes", "");
        boolean saved = form.show(this, "Save", () -> {
            Beneficiary b = form.chosen("Beneficiary");
            controller.recordService(b.getId(), form.required("Service given"), 0, form.get("Notes"));
        });
        if (saved) showSuccess("Service recorded.");
    }
}
