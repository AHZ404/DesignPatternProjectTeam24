package donation.view;

import donation.controller.DonationController;
import donation.model.Donor;
import ui.FormDialog;
import ui.ListPage;

import java.awt.Component;
import java.time.Year;
import java.util.List;

/** Admin screen: the list of donors. */
public final class DonorsPage extends ListPage<Donor> {
    private final DonationController controller;

    public DonorsPage(DonationController controller) {
        super("Donors", "People and companies who donate to the organization.",
                "No donors yet. Click \"Add donor\" to add the first one.",
                "Name", "Email", "Phone", "Tax ID");
        this.controller = controller;

        mainButton("+ Add donor", this::add);
        rowButton("Edit", "Change the selected donor's details", d -> true, d -> {
            if (edit(this, controller, d)) showSuccess("Saved the changes to " + d.getName() + ".");
        });
        rowButton("Tax statement", "Show all donations of the selected donor in one year", d -> true,
                d -> {
                    Integer year = chooseYear(this);
                    if (year != null) showText("Tax statement", controller.generateTaxSummary(d.getDonorId(), year));
                });
        rowButton("Delete", "Only possible for donors without donations", d -> true, d -> {
            if (confirm("Delete the donor " + d.getName() + "?"))
                run("Deleted " + d.getName() + ".", () -> controller.deleteDonor(d.getDonorId()));
        });
    }

    @Override protected List<Donor> items() { return controller.listDonors(); }
    @Override protected Object id(Donor d) { return d.getDonorId(); }
    @Override protected Object[] row(Donor d) {
        return new Object[]{d.getName(), d.getEmail(), d.getPhone(), d.getTaxId()};
    }

    static Integer chooseYear(Component parent) {
        String text = javax.swing.JOptionPane.showInputDialog(parent, "Tax year", Year.now().toString());
        if (text == null) return null;
        if (!text.trim().matches("[1-9][0-9]{3}")) throw new IllegalArgumentException("Enter a four-digit year.");
        return Integer.valueOf(text.trim());
    }

    private void add() {
        FormDialog form = form("Add donor", new Donor(0, "", "", "", ""));
        if (form.show(this, "Add donor", () -> controller.addDonor(form.required("Name"),
                form.get("Email"), form.get("Phone"), form.get("Tax ID"))))
            showSuccess("Added " + form.get("Name") + ".");
    }

    /** Also used by the donor's own profile screen. */
    public static boolean edit(Component parent, DonationController controller, Donor donor) {
        FormDialog form = form("Edit " + donor.getName(), donor);
        return form.show(parent, "Save changes", () -> controller.updateDonor(donor.getDonorId(),
                form.required("Name"), form.get("Email"), form.get("Phone"), form.get("Tax ID")));
    }

    private static FormDialog form(String title, Donor donor) {
        return new FormDialog(title).text("Name", donor.getName()).text("Email", donor.getEmail())
                .text("Phone", donor.getPhone()).text("Tax ID", donor.getTaxId());
    }
}
