package donation.service;

import beneficiary.model.Resource;
import communication.model.RecipientRole;
import database.JsonRepository;
import donation.model.Donation;
import donation.model.Donor;
import donation.proxy.DonationAccess;
import donation.strategy.IPaymentStrategy;
import donation.strategy.InKindPayment;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/** DESIGN PATTERN: Proxy (Real Subject). Does the real donation work; screens reach it through DonationProxy. */
public class DonationService implements DonationAccess {
    private static final String LINE = "=========================================\n";
    private final JsonRepository repository;

    public DonationService(JsonRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    // ---- Donors ----

    @Override
    public Donor addDonor(String name, String email, String phone, String taxId) {
        requireName(name);
        return repository.update(db -> {
            Donor donor = new Donor(db.nextUserId++, name.trim(), email.trim(), phone.trim(), taxId.trim());
            db.donors.put(donor.getDonorId(), donor);
            return donor;
        });
    }

    @Override
    public List<Donor> listDonors() {
        return repository.read(db -> new ArrayList<>(db.donors.values()));
    }

    @Override
    public void updateDonor(int donorId, String name, String email, String phone, String taxId) {
        requireName(name);
        repository.update(db -> {
            Donor donor = db.donors.get(donorId);
            if (donor == null) throw new IllegalArgumentException("Donor not found.");
            donor.setName(name);
            donor.setEmail(email);
            donor.setPhone(phone);
            donor.setTaxId(taxId);
            return null;
        });
    }

    @Override
    public void deleteDonor(int donorId) {
        repository.update(db -> {
            if (db.donations.values().stream().anyMatch(d -> d.getDonorId() == donorId))
                throw new IllegalStateException("This donor has donations. Keep the account for receipts and tax history.");
            if (db.registrations.values().stream().anyMatch(r -> r.belongsTo(RecipientRole.DONOR, donorId)))
                throw new IllegalStateException("This donor has event tickets. Keep the account for attendance history.");
            if (db.donors.remove(donorId) == null) throw new IllegalArgumentException("Donor not found.");
            return null;
        });
    }

    private static void requireName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Enter the donor's name.");
    }

    // ---- Donations ----

    /** Processes the payment, then adds the money or items to the inventory so they can be given to beneficiaries. */
    @Override
    public Donation recordDonation(int donorId, double amount, IPaymentStrategy method) {
        int quantity = stockQuantity(amount, method);
        return repository.update(db -> {
            if (!db.donors.containsKey(donorId)) throw new IllegalArgumentException("Donor not found.");

            Donation donation = new Donation(db.nextDonationId++, donorId, amount, new Date(), "PENDING", method);
            if (donation.processDonation()) { // Strategy: the chosen payment method does the work
                int id = db.nextId++;
                db.resources.put(id, method instanceof InKindPayment item
                        ? new Resource(id, item.getItemName(), item.getItemCategory(), quantity)
                        : new Resource(id, "Funds (" + method.getMethodName() + ")", Resource.MONEY, quantity));
                donation.setResourceId(id);
            }
            db.donations.put(donation.getDonationId(), donation);
            return donation;
        });
    }

    /** Items are stocked in units and money is stocked in cents. */
    private static int stockQuantity(double amount, IPaymentStrategy method) {
        if (!Double.isFinite(amount) || amount <= 0 || method == null)
            throw new IllegalArgumentException("Choose a payment method and enter an amount above zero.");
        try {
            int cents = BigDecimal.valueOf(amount).movePointRight(2).intValueExact();
            return method instanceof InKindPayment item ? item.getUnitQuantity() : cents;
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Enter an amount with at most two decimal places.");
        }
    }

    @Override
    public List<Donation> listDonations() {
        return repository.read(db -> new ArrayList<>(db.donations.values()));
    }

    /** Deletes the donation and takes what it added back out of the inventory. */
    @Override
    public void deleteDonation(int donationId) {
        repository.update(db -> {
            Donation donation = db.donations.get(donationId);
            if (donation == null) throw new IllegalArgumentException("Donation not found.");

            if ("COMPLETED".equals(donation.getStatus())) {
                int id = donation.getResourceId();
                Resource resource = db.resources.get(id);
                if (resource == null)
                    throw new IllegalStateException("This donation is not linked to the inventory. Keep it as history.");
                if (db.distributions.values().stream().anyMatch(d -> d.getResourceId() == id)
                        || db.requests.values().stream().anyMatch(q -> q.getResourceId() == id))
                    throw new IllegalStateException("This donation was already used to help a beneficiary, so it cannot be deleted.");

                int left = resource.getStock() - stockQuantity(donation.getAmount(), donation.getPaymentStrategy());
                if (left < 0) throw new IllegalStateException("There is not enough stock left to reverse this donation.");
                if (left == 0) db.resources.remove(id);
                else db.resources.put(id, new Resource(id, resource.getName(), resource.getCategory(), left));
            }
            db.donations.remove(donationId);
            return null;
        });
    }

    // ---- Documents ----

    @Override
    public String generateReceipt(int donationId) {
        return repository.read(db -> {
            Donation donation = db.donations.get(donationId);
            if (donation == null) throw new IllegalArgumentException("Donation not found.");
            Donor donor = db.donors.get(donation.getDonorId());

            String receipt = LINE + "        OFFICIAL DONATION RECEIPT\n" + LINE
                    + "Receipt No   : REC-" + donation.getDonationId() + "\n"
                    + "Date         : " + donation.getDonationDate() + "\n"
                    + "Donor Name   : " + donor.getName() + "\n"
                    + "Tax ID / SSN : " + donor.getTaxId() + "\n"
                    + "Method       : " + donation.getPaymentStrategy().getMethodName() + "\n";
            if (donation.getPaymentStrategy() instanceof InKindPayment item) {
                receipt += "Item         : " + item.getItemName() + " (" + item.getItemCategory() + ")\n"
                        + "Quantity     : " + item.getUnitQuantity() + "\n"
                        + "Est. Value   : " + money(donation.getAmount()) + "\n";
            } else {
                receipt += "Amount       : " + money(donation.getAmount()) + "\n";
            }
            return receipt + "Status       : " + donation.getStatus() + "\n" + LINE
                    + "Thank you for your generous contribution!\n";
        });
    }

    @Override
    public String generateTaxSummary(int donorId, int year) {
        return repository.read(db -> {
            Donor donor = db.donors.get(donorId);
            if (donor == null) throw new IllegalArgumentException("Donor not found.");

            StringBuilder text = new StringBuilder(LINE + "      ANNUAL TAX DEDUCTION STATEMENT\n" + LINE
                    + "Taxpayer Name : " + donor.getName() + "\n"
                    + "Tax ID / SSN  : " + donor.getTaxId() + "\n"
                    + "Tax Year      : " + year + "\n" + LINE);
            double total = 0;
            for (Donation donation : db.donations.values()) {
                int donationYear = donation.getDonationDate().toInstant().atZone(ZoneId.systemDefault()).getYear();
                if (donation.getDonorId() != donorId || donationYear != year
                        || !"COMPLETED".equals(donation.getStatus())) continue;
                text.append("- ").append(donation.getDonationDate()).append(" | ")
                        .append(donation.getPaymentStrategy().getMethodName()).append(" | ")
                        .append(money(donation.getAmount())).append("\n");
                total += donation.getAmount();
            }
            return text + LINE + "TOTAL TAX-DEDUCTIBLE CONTRIBUTIONS: " + money(total) + "\n";
        });
    }

    private static String money(double amount) { return String.format("$%.2f", amount); }
}
