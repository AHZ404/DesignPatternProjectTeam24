package beneficiary.view;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;

import java.util.List;

/** The options of the "Beneficiary" field in the forms: everyone for the admin, only themselves for a beneficiary. */
final class BeneficiaryChoice {
    private BeneficiaryChoice() { }

    static List<Beneficiary> options(BeneficiaryController controller, Integer me) {
        List<Beneficiary> options = me == null ? controller.listBeneficiaries("") : List.of(controller.getBeneficiary(me));
        if (options.isEmpty()) throw new IllegalStateException("Add a beneficiary first, on the Beneficiaries screen.");
        return options;
    }
}
