package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.AssistanceRequest;
import beneficiary.model.Beneficiary;
import beneficiary.model.Resource;
import ui.FormDialog;
import ui.ListPage;

import java.util.List;

/** Requests for items or services. The admin fulfils them; a beneficiary creates and cancels their own. */
public final class RequestsPage extends ListPage<AssistanceRequest> {
    private static final String ITEM = "An item or money", SERVICE = "A service";
    private final BeneficiaryController controller;
    private final Integer me; // null for the admin, otherwise the signed-in beneficiary

    public RequestsPage(BeneficiaryController controller, Integer me) {
        super(me == null ? "Requests" : "My requests",
                me == null ? "Select an open request and click \"Give help\" to fulfil it."
                           : "Ask the organization for items or services, and follow the progress.",
                "No requests yet. Click \"New request\" to create one.",
                "Beneficiary", "Requested", "Reason", "Quantity", "Given", "Status", "Date");
        this.controller = controller;
        this.me = me;

        mainButton("+ New request", this::add);
        if (me == null)
            rowButton("Give help", "Fulfil the selected open request", AssistanceRequest::isOpen, this::giveHelp);
        rowButton("Cancel request", "Only open requests can be cancelled", AssistanceRequest::isOpen, r -> {
            if (confirm("Cancel this request?"))
                run("Request cancelled.", () -> controller.cancelRequest(r.getId()));
        });
    }

    @Override protected List<AssistanceRequest> items() {
        return controller.listRequests().stream().filter(r -> me == null || r.getBeneficiaryId() == me).toList();
    }
    @Override protected Object id(AssistanceRequest r) { return r.getId(); }
    @Override protected Object[] row(AssistanceRequest r) {
        String name = controller.beneficiaryName(r.getBeneficiaryId());
        if (r.getType() == AssistanceRequest.Type.SERVICE)
            return new Object[]{name, "Service", r.getDescription(), "", "", r.getStatus(), r.getCreatedAt()};
        Resource item = controller.getResource(r.getResourceId());
        return new Object[]{name, item.getName(), r.getDescription(), item.format(r.getQuantity()),
                item.format(r.getFulfilledQuantity()), r.getStatus(), r.getCreatedAt()};
    }

    private void add() {
        List<Resource> stock = controller.listResources();
        FormDialog form = new FormDialog("New request")
                .choice("Beneficiary", BeneficiaryChoice.options(controller, me))
                .choice("What is needed?", stock.isEmpty() ? List.of(SERVICE) : List.of(ITEM, SERVICE))
                .choice("Item", stock).text("Quantity or amount", "1").text("Reason or details", "")
                .showWhen("Item", "What is needed?", ITEM).showWhen("Quantity or amount", "What is needed?", ITEM);
        boolean saved = form.show(this, "Send request", () -> {
            Beneficiary b = form.chosen("Beneficiary");
            if (form.chosen("What is needed?").equals(SERVICE)) {
                controller.requestService(b.getId(), form.required("Reason or details"));
            } else {
                Resource item = form.chosen("Item");
                controller.requestResource(b.getId(), item.getId(), item.parse(form.get("Quantity or amount")),
                        form.get("Reason or details"));
            }
        });
        if (saved) showSuccess("Request sent.");
    }

    private void giveHelp(AssistanceRequest r) {
        String name = controller.beneficiaryName(r.getBeneficiaryId());
        if (r.getType() == AssistanceRequest.Type.SERVICE) {
            FormDialog form = new FormDialog("Give service to " + name)
                    .text("Service given", r.getDescription()).text("Notes", "");
            if (form.show(this, "Save", () -> controller.recordService(r.getBeneficiaryId(),
                    form.required("Service given"), r.getId(), form.get("Notes"))))
                showSuccess("Service recorded. The request is fulfilled.");
            return;
        }
        Resource item = controller.getResource(r.getResourceId());
        int remaining = r.getQuantity() - r.getFulfilledQuantity();
        FormDialog form = new FormDialog("Give " + item.getName() + " to " + name)
                .text("Quantity to give", item.format(remaining).replace("$", "")).text("Notes", "");
        if (form.show(this, "Give", () -> controller.distribute(r.getBeneficiaryId(), item.getId(),
                item.parse(form.get("Quantity to give")), r.getId(), form.get("Notes"))))
            showSuccess("Given to " + name + ". The inventory was updated.");
    }
}
