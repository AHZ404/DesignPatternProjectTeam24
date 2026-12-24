package donation.controller;

import donation.decorator.FeeCoveredPayment;
import donation.model.Donation;
import donation.model.Donor;
import donation.proxy.DonationAccess;
import donation.strategy.CashPayment;
import donation.strategy.CheckPayment;
import donation.strategy.CreditCardPayment;
import donation.strategy.DebitCardPayment;
import donation.strategy.IPaymentStrategy;
import donation.strategy.InKindPayment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** MVC Controller for donors and donations. */
public class DonationController {
    public static final String CASH = "Cash", CREDIT_CARD = "Credit Card", DEBIT_CARD = "Debit Card",
            CHECK = "Check", IN_KIND = "In-Kind Item";

    private final DonationAccess donations; // Proxy: this is a DonationProxy, used through the shared interface

    public DonationController(DonationAccess donations) {
        this.donations = Objects.requireNonNull(donations);
    }

    public Donor addDonor(String name, String email, String phone, String taxId) {
        return donations.addDonor(name, email, phone, taxId);
    }

    public List<Donor> listDonors() { return donations.listDonors(); }

    public Donor getDonor(int id) {
        return listDonors().stream().filter(d -> d.getDonorId() == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Donor not found."));
    }

    public void updateDonor(int id, String name, String email, String phone, String taxId) {
        donations.updateDonor(id, name, email, phone, taxId);
    }

    public void deleteDonor(int id) { donations.deleteDonor(id); }

    /** @param details card: transaction ID; check: number, bank; in-kind: item, category, quantity */
    public Donation submitDonation(int donorId, double amount, String choice, boolean coverFee, String... details) {
        // Strategy: pick the payment algorithm at runtime
        IPaymentStrategy method = switch (choice) {
            case CASH        -> new CashPayment();
            case CREDIT_CARD -> new CreditCardPayment(details[0]);
            case DEBIT_CARD  -> new DebitCardPayment(details[0]);
            case CHECK       -> new CheckPayment(details[0], details[1]);
            case IN_KIND     -> new InKindPayment(details[0], details[1], Integer.parseInt(details[2]));
            default -> throw new IllegalArgumentException("Unknown payment method.");
        };
        // Decorator: wrap a card payment so it also charges the 3% fee
        if (coverFee && (choice.equals(CREDIT_CARD) || choice.equals(DEBIT_CARD)))
            method = new FeeCoveredPayment(method);

        return donations.recordDonation(donorId, amount, method);
    }

    /** Totals are limited to the donations visible through this controller's proxy. */
    public String donationSummary(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) throw new IllegalArgumentException("End date must be on or after the start date.");
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        int count = 0;
        for (Donation donation : listDonations()) {
            LocalDate date = donation.getDonationDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if (!"COMPLETED".equals(donation.getStatus()) || date.isBefore(from) || date.isAfter(to)) continue;
            String method = donation.getPaymentStrategy().getMethodName();
            totals.merge(method, BigDecimal.valueOf(donation.getAmount()), BigDecimal::add);
            count++;
        }
        StringBuilder report = new StringBuilder("Completed donations from " + from + " to " + to + "\n");
        report.append("Donation count = ").append(count).append("\n\n");
        totals.forEach((name, value) -> report.append(name).append("   $").append(value.setScale(2)).append("\n"));
        return report.append("\nIn-kind donations use estimated values. Card fees are excluded.").toString();
    }

    public List<Donation> listDonations() { return donations.listDonations(); }
    public void deleteDonation(int donationId) { donations.deleteDonation(donationId); }
    public String generateReceipt(int donationId) { return donations.generateReceipt(donationId); }
    public String generateTaxSummary(int donorId, int year) { return donations.generateTaxSummary(donorId, year); }
}
