package donation.service;

import donation.model.Donation;
import donation.model.Donor;
import donation.model.IPaymentStrategy;
import java.util.List;

public interface DonationAccess {

    Donor addDonor(
            String name,
            String email,
            String phone,
            String taxId
    );

    List<Donor> listDonors();

    void updateDonor(
            int id,
            String name,
            String email,
            String phone,
            String taxId
    );

    void deleteDonor(int id);

    Donation recordDonation(
            int donorId,
            double amount,
            IPaymentStrategy method
    );

    List<Donation> listDonations();

    void deleteDonation(int donationId);

    String generateReceipt(int donationId);

    String generateTaxSummary(int donorId, int year);
}