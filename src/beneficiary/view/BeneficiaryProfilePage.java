package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import ui.ProfilePage;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** The beneficiary's own account. */
public final class BeneficiaryProfilePage extends ProfilePage {
    private final BeneficiaryController controller;
    private final int beneficiaryId;

    public BeneficiaryProfilePage(BeneficiaryController controller, int beneficiaryId, Consumer<Runnable> closeAccount) {
        super("Your beneficiary account.");
        this.controller = controller;
        this.beneficiaryId = beneficiaryId;
        topButton("View my history", "Everything you asked for and received", () ->
                showText("Assistance history", controller.history(beneficiaryId)));
        topButton("Delete my account", "Only possible without any history", () -> {
            if (confirm("Delete your account?")) closeAccount.accept(() -> controller.deleteBeneficiary(beneficiaryId));
        });
        mainButton("Edit profile", () -> {
            if (BeneficiariesPage.edit(this, controller, controller.getBeneficiary(beneficiaryId))) showSuccess("Profile saved.");
        });
    }

    @Override
    protected Map<String, String> details() {
        Beneficiary me = controller.getBeneficiary(beneficiaryId);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("Name", me.getName());
        details.put("Phone or email", me.getContact());
        details.put("Address", me.getAddress());
        return details;
    }
}
