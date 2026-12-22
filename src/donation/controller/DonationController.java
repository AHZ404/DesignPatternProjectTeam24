package donation.controller;

import donation.model.*;
import donation.service.DonationAccess;

import java.util.List;
import java.util.Objects;

public class DonationController {

    // Proxy Pattern: depend on the shared interface
    private final DonationAccess donationService;

    public DonationController(
            DonationAccess donationService) {

        this.donationService =
                Objects.requireNonNull(donationService);
    }

    // DONOR MANAGEMENT

    public Donor addDonor(String name,
                          String email,
                          String phone,
                          String taxId) {

        return donationService.addDonor(
                name,
                email,
                phone,
                taxId
        );
    }

    public List<Donor> listDonors() {

        return donationService.listDonors();
    }

    public void updateDonor(int id,
                            String name,
                            String email,
                            String phone,
                            String taxId) {

        donationService.updateDonor(
                id,
                name,
                email,
                phone,
                taxId
        );
    }

    public void deleteDonor(int id) {

        donationService.deleteDonor(id);
    }

    // DONATION MANAGEMENT

    public Donation submitDonation(
            int donorId,
            String choice,
            String[] fields,
            boolean coverFee) {

        double amount =
                Double.parseDouble(fields[0]);

        // Strategy Pattern
        IPaymentStrategy method = switch (choice) {

            case "Cash" ->
                    new CashPayment();

            case "Credit Card" ->
                    new CreditCardPayment(fields[1]);

            case "Debit Card" ->
                    new DebitCardPayment(fields[1]);

            case "Check" ->
                    new CheckPayment(
                            fields[1],
                            fields[2]
                    );

            case "In-Kind Item" ->
                    new InKindPayment(
                            fields[1],
                            fields[2],
                            Integer.parseInt(fields[3])
                    );

            default ->
                    throw new IllegalArgumentException(
                            "Unknown payment method."
                    );
        };

        // Decorator Pattern
        if (coverFee && choice.endsWith("Card")) {

            method = new FeeCoveredPayment(method);
        }

        return recordDonation(
                donorId,
                amount,
                method
        );
    }

    public Donation recordDonation(
            int donorId,
            double amount,
            IPaymentStrategy strategy) {

        return donationService.recordDonation(
                donorId,
                amount,
                strategy
        );
    }

    public List<Donation> listDonations() {

        return donationService.listDonations();
    }

    public void deleteDonation(int donationId) {

        donationService.deleteDonation(donationId);
    }

    // DOCUMENTS

    public String generateReceipt(int donationId) {

        return donationService.generateReceipt(
                donationId
        );
    }

    public String generateTaxSummary(
            int donorId,
            int year) {

        return donationService.generateTaxSummary(
                donorId,
                year
        );
    }
}