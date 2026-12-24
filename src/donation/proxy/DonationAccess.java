package donation.proxy;

import donation.model.Donation;
import donation.model.Donor;
import donation.strategy.IPaymentStrategy;

import java.util.List;

/** DESIGN PATTERN: Proxy (Subject). Shared by the real DonationService and the DonationProxy in front of it. */
public interface DonationAccess {
    Donor addDonor(String name, String email, String phone, String taxId);
    List<Donor> listDonors();
    void updateDonor(int id, String name, String email, String phone, String taxId);
    void deleteDonor(int id);

    Donation recordDonation(int donorId, double amount, IPaymentStrategy method);
    List<Donation> listDonations();
    void deleteDonation(int donationId);

    String generateReceipt(int donationId);
    String generateTaxSummary(int donorId, int year);
}
