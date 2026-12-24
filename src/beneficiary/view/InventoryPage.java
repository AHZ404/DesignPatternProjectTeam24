package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import beneficiary.model.Resource;
import ui.FormDialog;
import ui.ListPage;

import java.util.List;

/** Admin screen: the items and money available to give. */
public final class InventoryPage extends ListPage<Resource> {
    private final BeneficiaryController controller;

    public InventoryPage(BeneficiaryController controller) {
        super("Inventory", "Items and money that can be given to beneficiaries. Donations appear here automatically.",
                "The inventory is empty. Add an item here, or record a donation.",
                "Item", "Category", "Available");
        this.controller = controller;

        mainButton("+ Add item", this::add);
        rowButton("Give to beneficiary", "Give some of this item directly, without a request",
                r -> r.getStock() > 0, this::give);
        rowButton("Add stock", "Increase the available quantity", r -> true, this::restock);
        rowButton("Delete", "Only possible for items that were never requested, given or donated", r -> true, r -> {
            if (confirm("Delete " + r.getName() + " from the inventory?"))
                run("Deleted " + r.getName() + ".", () -> controller.deleteResource(r.getId()));
        });
    }

    @Override protected List<Resource> items() { return controller.listResources(); }
    @Override protected Object id(Resource r) { return r.getId(); }
    @Override protected Object[] row(Resource r) {
        return new Object[]{r.getName(), r.money() ? "Money" : r.getCategory(), r.format(r.getStock())};
    }

    private void add() {
        FormDialog form = new FormDialog("Add item").text("Name", "").text("Category", "").text("Quantity", "1");
        if (form.show(this, "Add item", () -> controller.addResource(form.required("Name"),
                form.required("Category"), form.number("Quantity"))))
            showSuccess("Added " + form.get("Name") + " to the inventory.");
    }

    private void restock(Resource r) {
        FormDialog form = new FormDialog("Add stock: " + r.getName()).text("Quantity to add", "1");
        if (form.show(this, "Add stock", () -> controller.restock(r.getId(), r.parse(form.get("Quantity to add")))))
            showSuccess("Added stock to " + r.getName() + ".");
    }

    private void give(Resource r) {
        FormDialog form = new FormDialog("Give " + r.getName())
                .choice("Beneficiary", BeneficiaryChoice.options(controller, null))
                .text("Quantity (" + r.format(r.getStock()) + " available)", "1").text("Notes", "");
        boolean saved = form.show(this, "Give", () -> {
            Beneficiary b = form.chosen("Beneficiary");
            controller.distribute(b.getId(), r.getId(),
                    r.parse(form.get("Quantity (" + r.format(r.getStock()) + " available)")), 0, form.get("Notes"));
        });
        if (saved) showSuccess("Given. The inventory was updated.");
    }
}
