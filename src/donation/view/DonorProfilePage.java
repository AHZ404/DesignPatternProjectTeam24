package donation.view;

import donation.controller.DonationController;
import donation.model.Donor;
import ui.ProfilePage;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** The donor's own account. */
public final class DonorProfilePage extends ProfilePage {
    private final DonationController controller;
    private final int donorId;

    public DonorProfilePage(DonationController controller, int donorId, Consumer<Runnable> closeAccount) {
        super("Your donor account.");
        this.controller = controller;
        this.donorId = donorId;
        topButton("Tax statement", "Choose a year for your donations", () -> {
            Integer year = DonorsPage.chooseYear(this);
            if (year != null) showText("Tax statement", controller.generateTaxSummary(donorId, year));
        });
        topButton("Delete my account", "Only possible without donations", () -> {
            if (confirm("Delete your account?")) closeAccount.accept(() -> controller.deleteDonor(donorId));
        });
        mainButton("Edit profile", () -> {
            if (DonorsPage.edit(this, controller, controller.getDonor(donorId))) showSuccess("Profile saved.");
        });
    }

    @Override
    protected Map<String, String> details() {
        Donor me = controller.getDonor(donorId);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Name", me.getName());
        details.put("Email", me.getEmail());
        details.put("Phone", me.getPhone());
        details.put("Tax ID", me.getTaxId());
        return details;
    }
}
