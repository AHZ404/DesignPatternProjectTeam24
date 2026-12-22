package donation.service;

import donation.model.Donation;
import donation.model.Donor;
import donation.model.IPaymentStrategy;
import java.util.List;

public final class DonationProxy implements DonationAccess {

    private final DonationService realService;

    private final boolean admin;

    private final int currentDonorId;

    private DonationProxy(
            DonationService service,
            boolean admin,
            int donorId) {

        this.realService = service;
        this.admin = admin;
        this.currentDonorId = donorId;
    }

    public static DonationProxy forAdmin(
            DonationService service) {

        return new DonationProxy(service, true, 0);
    }

    public static DonationProxy forDonor(
            DonationService service,
            int donorId) {

        if (donorId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid donor ID."
            );
        }

        return new DonationProxy(
                service, false, donorId
        );
    }

    private void requireAdmin() {

        if (!admin) {
            throw new SecurityException(
                    "Administrator access required."
            );
        }
    }

    private void requireOwner(int donorId) {

        if (!admin && donorId != currentDonorId) {
            throw new SecurityException(
                    "You can only access your own account."
            );
        }
    }

    @Override
    public Donor addDonor(
            String name,
            String email,
            String phone,
            String taxId) {

        requireAdmin();

        return realService.addDonor(
                name, email, phone, taxId
        );
    }

    @Override
    public List<Donor> listDonors() {

        List<Donor> donors =
                realService.listDonors();

        if (admin) {
            return donors;
        }

        return donors.stream()
                .filter(d ->
                        d.getDonorId() == currentDonorId
                )
                .toList();
    }

    @Override
    public void updateDonor(
            int id,
            String name,
            String email,
            String phone,
            String taxId) {

        requireOwner(id);

        realService.updateDonor(
                id, name, email, phone, taxId
        );
    }

    @Override
    public void deleteDonor(int id) {

        requireOwner(id);

        realService.deleteDonor(id);
    }

    @Override
    public Donation recordDonation(
            int donorId,
            double amount,
            IPaymentStrategy method) {

        requireOwner(donorId);

        return realService.recordDonation(
                donorId, amount, method
        );
    }

    @Override
    public List<Donation> listDonations() {

        List<Donation> donations =
                realService.listDonations();

        if (admin) {
            return donations;
        }

        return donations.stream()
                .filter(d ->
                        d.getDonorId() == currentDonorId
                )
                .toList();
    }

    @Override
    public void deleteDonation(int donationId) {

        requireAdmin();

        realService.deleteDonation(donationId);
    }

    @Override
    public String generateReceipt(int donationId) {

        if (!admin && listDonations().stream()
                .noneMatch(d ->
                        d.getDonationId() == donationId)) {

            throw new SecurityException(
                    "You can only view your own receipts."
            );
        }

        return realService.generateReceipt(
                donationId
        );
    }

    @Override
    public String generateTaxSummary(
            int donorId,
            int year) {

        requireOwner(donorId);

        return realService.generateTaxSummary(
                donorId, year
        );
    }
}