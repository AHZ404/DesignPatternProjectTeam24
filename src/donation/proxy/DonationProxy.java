package donation.proxy;

import donation.model.Donation;
import donation.model.Donor;
import donation.service.DonationService;
import donation.strategy.IPaymentStrategy;

import java.util.List;

/**
 * DESIGN PATTERN: Proxy (Protection Proxy). Checks who is asking before calling the real DonationService.
 * An admin can do everything. A donor can only reach their own account and donations.
 */
public final class DonationProxy implements DonationAccess {
    private final DonationService realService;
    private final boolean admin;
    private final int currentDonorId;

    private DonationProxy(DonationService realService, boolean admin, int currentDonorId) {
        this.realService = realService;
        this.admin = admin;
        this.currentDonorId = currentDonorId;
    }

    public static DonationProxy forAdmin(DonationService service) {
        return new DonationProxy(service, true, 0);
    }

    public static DonationProxy forDonor(DonationService service, int donorId) {
        return new DonationProxy(service, false, donorId);
    }

    // ---- Access checks ----

    private void requireAdmin() {
        if (!admin) throw new SecurityException("Administrator access required.");
    }

    private void requireOwner(int donorId) {
        if (!admin && donorId != currentDonorId)
            throw new SecurityException("You can only access your own account.");
    }

    // ---- Donors ----

    @Override
    public Donor addDonor(String name, String email, String phone, String taxId) {
        requireAdmin();
        return realService.addDonor(name, email, phone, taxId);
    }

    @Override
    public List<Donor> listDonors() {
        return realService.listDonors().stream()
                .filter(d -> admin || d.getDonorId() == currentDonorId).toList();
    }

    @Override
    public void updateDonor(int id, String name, String email, String phone, String taxId) {
        requireOwner(id);
        realService.updateDonor(id, name, email, phone, taxId);
    }

    @Override
    public void deleteDonor(int id) {
        requireOwner(id);
        realService.deleteDonor(id);
    }

    // ---- Donations ----

    @Override
    public Donation recordDonation(int donorId, double amount, IPaymentStrategy method) {
        requireOwner(donorId);
        return realService.recordDonation(donorId, amount, method);
    }

    @Override
    public List<Donation> listDonations() {
        return realService.listDonations().stream()
                .filter(d -> admin || d.getDonorId() == currentDonorId).toList();
    }

    @Override
    public void deleteDonation(int donationId) {
        requireAdmin();
        realService.deleteDonation(donationId);
    }

    // ---- Documents ----

    @Override
    public String generateReceipt(int donationId) {
        if (!admin && listDonations().stream().noneMatch(d -> d.getDonationId() == donationId))
            throw new SecurityException("You can only view your own receipts.");
        return realService.generateReceipt(donationId);
    }

    @Override
    public String generateTaxSummary(int donorId, int year) {
        requireOwner(donorId);
        return realService.generateTaxSummary(donorId, year);
    }
}
