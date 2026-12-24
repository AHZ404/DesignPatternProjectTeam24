package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import ui.FormDialog;
import ui.ListPage;

import java.awt.Component;
import java.util.List;

/** Admin screen: the list of beneficiaries. */
public final class BeneficiariesPage extends ListPage<Beneficiary> {
    private final BeneficiaryController controller;

    public BeneficiariesPage(BeneficiaryController controller) {
        super("Beneficiaries", "People and families who receive help.",
                "No beneficiaries yet. Click \"Add beneficiary\" to add the first one.",
                "Name", "Contact", "Address", "Needs status");
        this.controller = controller;

        mainButton("+ Add beneficiary", this::add);
        rowButton("Edit", "Change the selected beneficiary's details", b -> true, b -> {
            if (edit(this, controller, b)) showSuccess("Saved the changes to " + b.getName() + ".");
        });
        rowButton("Change needs status", "Mark the needs as pending, in progress or fulfilled", b -> true, this::changeStatus);
        rowButton("View history", "Show everything this beneficiary received", b -> true,
                b -> showText("Assistance history", controller.history(b.getId())));
        rowButton("Delete", "Only possible for beneficiaries without any history", b -> true, b -> {
            if (confirm("Delete the beneficiary " + b.getName() + "?"))
                run("Deleted " + b.getName() + ".", () -> controller.deleteBeneficiary(b.getId()));
        });
    }

    @Override protected List<Beneficiary> items() { return controller.listBeneficiaries(""); }
    @Override protected Object id(Beneficiary b) { return b.getId(); }
    @Override protected Object[] row(Beneficiary b) {
        return new Object[]{b.getName(), b.getContact(), b.getAddress(), b.getStatus()};
    }

    private void add() {
        FormDialog form = form("Add beneficiary", "", "", "");
        if (form.show(this, "Add beneficiary", () -> controller.register(form.required("Name"),
                form.required("Phone or email"), form.get("Address"))))
            showSuccess("Added " + form.get("Name") + ".");
    }

    private void changeStatus(Beneficiary b) {
        FormDialog form = new FormDialog("Needs status of " + b.getName())
                .choice("Status", List.of(Beneficiary.Status.values())).select("Status", b.getStatus());
        if (form.show(this, "Save", () -> controller.setStatus(b.getId(), form.chosen("Status"))))
            showSuccess("Changed the needs status of " + b.getName() + ".");
    }

    /** Also used by the beneficiary's own profile screen. */
    public static boolean edit(Component parent, BeneficiaryController controller, Beneficiary b) {
        FormDialog form = form("Edit " + b.getName(), b.getName(), b.getContact(), b.getAddress());
        return form.show(parent, "Save changes", () -> controller.update(b.getId(), form.required("Name"),
                form.required("Phone or email"), form.get("Address")));
    }

    private static FormDialog form(String title, String name, String contact, String address) {
        return new FormDialog(title).text("Name", name).text("Phone or email", contact).text("Address", address);
    }
}
