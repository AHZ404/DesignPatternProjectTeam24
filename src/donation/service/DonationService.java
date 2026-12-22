package donation.service;

import beneficiary.model.Resource;
import database.JsonRepository;
import donation.model.*;

import java.util.*;

public class DonationService implements DonationAccess {

    private final JsonRepository repository;

    public DonationService(JsonRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    // DONOR MANAGEMENT

    @Override
    public Donor addDonor(String name, String email,
                          String phone, String taxId) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Donor name required");
        }

        return repository.update(db -> {

            Donor donor = new Donor(
                    db.nextUserId++,
                    name.trim(),
                    email.trim(),
                    phone.trim(),
                    taxId.trim()
            );

            db.donors.put(donor.getDonorId(), donor);

            return donor;
        });
    }

    @Override
    public List<Donor> listDonors() {

        return repository.read(db ->
                new ArrayList<>(db.donors.values())
        );
    }

    @Override
    public void updateDonor(int donorId, String name,
                            String email, String phone,
                            String taxId) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Donor name required."
            );
        }

        repository.update(db -> {

            Donor donor = db.donors.get(donorId);

            if (donor == null) {
                throw new IllegalArgumentException(
                        "Donor not found ID: " + donorId
                );
            }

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

            if (!db.donors.containsKey(donorId)) {
                throw new IllegalArgumentException(
                        "Donor not found ID: " + donorId
                );
            }

            if (db.donations.values().stream()
                    .anyMatch(d -> d.getDonorId() == donorId)) {

                throw new IllegalStateException(
                        "Keep this donor for receipt and tax history."
                );
            }

            if (db.registrations.values().stream().anyMatch(r ->
                    r.belongsTo(communication.model.RecipientRole.DONOR, donorId)))
                throw new IllegalStateException("This account has event tickets. Keep it for attendance history.");
            db.donors.remove(donorId);

            return null;
        });
    }

    // DONATION MANAGEMENT AND INVENTORY

    // Physical inventory uses units.
    // Financial inventory uses cents.

    private static int units(double amount,
                             IPaymentStrategy method) {

        if (!Double.isFinite(amount)
                || amount <= 0
                || method == null) {

            throw new IllegalArgumentException(
                    "Choose a payment method and enter a positive amount."
            );
        }

        try {

            var cents = java.math.BigDecimal
                    .valueOf(amount)
                    .movePointRight(2)
                    .toBigIntegerExact();

            return method instanceof InKindPayment item
                    ? item.getUnitQuantity()
                    : cents.intValueExact();

        } catch (ArithmeticException ex) {

            throw new IllegalArgumentException(
                    "Use at most two decimal places and a supported amount."
            );
        }
    }

    @Override
    public Donation recordDonation(int donorId,
                                   double amount,
                                   IPaymentStrategy method) {

        int quantity = units(amount, method);

        return repository.update(db -> {

            if (!db.donors.containsKey(donorId)) {
                throw new IllegalArgumentException(
                        "Donor not found."
                );
            }

            Donation donation = new Donation(
                    db.nextDonationId,
                    donorId,
                    amount,
                    new Date(),
                    "PENDING",
                    method
            );

            // Strategy Pattern
            if (donation.processDonation()) {

                int id = db.nextId++;

                Resource stock;

                if (method instanceof InKindPayment item) {

                    stock = new Resource(
                            id,
                            item.getItemName(),
                            item.getItemCategory(),
                            quantity
                    );

                } else {

                    stock = new Resource(
                            id,
                            "Funds in cents ("
                                    + method.getMethodName() + ")",
                            "FINANCIAL_CENTS",
                            quantity
                    );
                }

                db.resources.put(id, stock);

                donation.setResourceId(id);
            }

            db.donations.put(
                    db.nextDonationId++,
                    donation
            );

            return donation;
        });
    }

    @Override
    public List<Donation> listDonations() {

        return repository.read(db ->
                new ArrayList<>(db.donations.values())
        );
    }

    @Override
    public void deleteDonation(int donationId) {

        repository.update(db -> {

            if (!db.donations.containsKey(donationId)) {

                throw new IllegalArgumentException(
                        "Donation not found ID: " + donationId
                );
            }

            Donation donation =
                    db.donations.get(donationId);

            if ("COMPLETED".equals(donation.getStatus())) {

                int id = donation.getResourceId();

                Resource resource = db.resources.get(id);

                if (id == 0 || resource == null) {

                    throw new IllegalStateException(
                            "No verified inventory link. "
                                    + "Keep this historical donation."
                    );
                }

                if (db.distributions.values().stream()
                        .anyMatch(d -> d.getResourceId() == id)

                        || db.requests.values().stream()
                        .anyMatch(q -> q.getResourceId() == id)) {

                    throw new IllegalStateException(
                            "This donation is linked to assistance history."
                    );
                }

                int left = resource.getStock()
                        - units(
                        donation.getAmount(),
                        donation.getPaymentStrategy()
                );

                if (left < 0) {

                    throw new IllegalStateException(
                            "Insufficient stock to reverse donation."
                    );
                }

                if (left == 0) {

                    db.resources.remove(id);

                } else {

                    db.resources.put(
                            id,
                            new Resource(
                                    id,
                                    resource.getName(),
                                    resource.getCategory(),
                                    left
                            )
                    );
                }
            }

            db.donations.remove(donationId);

            return null;
        });
    }

    // RECEIPTS

    @Override
    public String generateReceipt(int donationId) {

        return repository.read(db -> {

            Donation d = db.donations.get(donationId);

            if (d == null) {
                throw new IllegalArgumentException(
                        "Invalid donation ID"
                );
            }

            Donor donor = db.donors.get(d.getDonorId());

            StringBuilder sb = new StringBuilder();

            sb.append("=========================================\n");

            sb.append("           OFFICIAL DONATION RECEIPT      \n");

            sb.append("=========================================\n");

            sb.append("Receipt No   : REC-")
                    .append(d.getDonationId())
                    .append("\n");

            sb.append("Date         : ")
                    .append(d.getDonationDate())
                    .append("\n");

            sb.append("Donor Name   : ")
                    .append(donor != null
                            ? donor.getName()
                            : "N/A")
                    .append("\n");

            sb.append("Tax ID / SSN : ")
                    .append(donor != null
                            ? donor.getTaxId()
                            : "N/A")
                    .append("\n");

            sb.append("Method       : ")
                    .append(
                            d.getPaymentStrategy()
                                    .getMethodName()
                    )
                    .append("\n");

            if (d.getPaymentStrategy()
                    instanceof InKindPayment inKind) {

                sb.append("Item Name    : ")
                        .append(inKind.getItemName())
                        .append("\n");

                sb.append("Category     : ")
                        .append(inKind.getItemCategory())
                        .append("\n");

                sb.append("Quantity     : ")
                        .append(inKind.getUnitQuantity())
                        .append("\n");

                sb.append("Est. Value   : $")
                        .append(
                                String.format(
                                        "%.2f",
                                        d.getAmount()
                                )
                        )
                        .append("\n");

            } else {

                sb.append("Amount/Value : $")
                        .append(
                                String.format(
                                        "%.2f",
                                        d.getAmount()
                                )
                        )
                        .append("\n");
            }

            sb.append("Status       : ")
                    .append(d.getStatus())
                    .append("\n");

            sb.append("=========================================\n");

            sb.append(
                    "Thank you for your generous contribution!\n"
            );

            return sb.toString();
        });
    }

    // TAX STATEMENTS

    @Override
    public String generateTaxSummary(int donorId,
                                     int year) {

        return repository.read(db -> {

            Donor donor = db.donors.get(donorId);

            if (donor == null) {

                throw new IllegalArgumentException(
                        "Donor not found ID: " + donorId
                );
            }

            double total = 0.0;

            StringBuilder sb = new StringBuilder();

            sb.append("=========================================\n");

            sb.append("      ANNUAL TAX DEDUCTION STATEMENT     \n");

            sb.append("=========================================\n");

            sb.append("Taxpayer Name : ")
                    .append(donor.getName())
                    .append("\n");

            sb.append("Tax ID / SSN  : ")
                    .append(donor.getTaxId())
                    .append("\n");

            sb.append("Tax Year      : ")
                    .append(year)
                    .append("\n");

            sb.append("-----------------------------------------\n");

            Calendar cal = Calendar.getInstance();

            for (Donation d : db.donations.values()) {

                if (d.getDonorId() == donorId
                        && "COMPLETED".equalsIgnoreCase(
                        d.getStatus()
                )) {

                    cal.setTime(d.getDonationDate());

                    if (cal.get(Calendar.YEAR) == year) {

                        sb.append(
                                String.format(
                                        "- %s | %-12s | $%.2f\n",
                                        d.getDonationDate(),
                                        d.getPaymentStrategy()
                                                .getMethodName(),
                                        d.getAmount()
                                )
                        );

                        total += d.getAmount();
                    }
                }
            }

            sb.append("-----------------------------------------\n");

            sb.append("TOTAL TAX-DEDUCTIBLE CONTRIBUTIONS: $")
                    .append(String.format("%.2f", total))
                    .append("\n");

            return sb.toString();
        });
    }
}