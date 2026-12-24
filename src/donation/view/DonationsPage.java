package donation.view;

import donation.controller.DonationController;
import donation.model.Donation;
import donation.model.Donor;
import ui.FormDialog;
import ui.ListPage;

import java.time.LocalDate;
import java.util.List;

import static donation.controller.DonationController.CASH;
import static donation.controller.DonationController.CHECK;
import static donation.controller.DonationController.CREDIT_CARD;
import static donation.controller.DonationController.DEBIT_CARD;
import static donation.controller.DonationController.IN_KIND;

/** The list of donations. The proxy inside the controller decides which donations the signed-in user can see. */
public final class DonationsPage extends ListPage<Donation> {
    private final DonationController controller;

    public DonationsPage(DonationController controller, boolean admin) {
        super(admin ? "Donations" : "My donations",
                admin ? "Every donation. Donated money and items are added to the inventory automatically."
                      : "Everything you have donated. Thank you!",
                "No donations yet. Click \"Add donation\" to record the first one.",
                "Donor", "Amount / value", "Payment method", "Status", "Date");
        this.controller = controller;

        mainButton("+ Add donation", this::add);
        rowButton("View receipt", "Show the official receipt", d -> true,
                d -> showText("Donation receipt", controller.generateReceipt(d.getDonationId())));
        if (admin) {
            topButton("Summary", "Completed donations by date range and payment method", this::summary);
            rowButton("Delete", "Removes the donation and takes it back out of the inventory", d -> true, d -> {
                if (confirm("Delete this donation and take it back out of the inventory?"))
                    run("Donation deleted.", () -> controller.deleteDonation(d.getDonationId()));
            });
        }
    }

    @Override protected List<Donation> items() { return controller.listDonations(); }
    @Override protected Object id(Donation d) { return d.getDonationId(); }
    @Override protected Object[] row(Donation d) {
        return new Object[]{controller.getDonor(d.getDonorId()).getName(), String.format("$%.2f", d.getAmount()),
                d.getPaymentStrategy().getMethodName(), status(d.getStatus()), d.getDonationDate()};
    }

    private static String status(String saved) { return saved.charAt(0) + saved.substring(1).toLowerCase(); }

    private void summary() {
        LocalDate today = LocalDate.now();
        FormDialog form = new FormDialog("Donation summary").date("From", today.withDayOfYear(1)).date("To", today);
        if (form.show(this, "View", () -> {
            if (form.dateOf("From").isAfter(form.dateOf("To")))
                throw new IllegalArgumentException("Choose a valid date range.");
        })) showText("Donation summary", controller.donationSummary(form.dateOf("From"), form.dateOf("To")));
    }

    private void add() {
        List<Donor> donors = controller.listDonors();
        if (donors.isEmpty()) throw new IllegalStateException("Add a donor first, on the Donors screen.");

        FormDialog form = new FormDialog("Add donation")
                .choice("Donor", donors)
                .choice("Payment method", List.of(CASH, CREDIT_CARD, DEBIT_CARD, CHECK, IN_KIND))
                .text("Amount or value ($)", "")
                .text("Card transaction ID", "TXN-" + System.currentTimeMillis())
                .check("Donor also pays the 3% card fee")
                .text("Check number", "").text("Bank name", "")
                .text("Item", "").text("Category", "").text("Quantity", "1");
        for (String label : List.of("Card transaction ID", "Donor also pays the 3% card fee"))
            form.showWhen(label, "Payment method", CREDIT_CARD, DEBIT_CARD);
        for (String label : List.of("Check number", "Bank name")) form.showWhen(label, "Payment method", CHECK);
        for (String label : List.of("Item", "Category", "Quantity")) form.showWhen(label, "Payment method", IN_KIND);

        boolean saved = form.show(this, "Add donation", () -> {
            Donor donor = form.chosen("Donor");
            String method = form.chosen("Payment method");
            String[] details = switch (method) {
                case CREDIT_CARD, DEBIT_CARD -> new String[]{form.required("Card transaction ID")};
                case CHECK -> new String[]{form.required("Check number"), form.required("Bank name")};
                case IN_KIND -> new String[]{form.required("Item"), form.required("Category"),
                        String.valueOf(form.number("Quantity"))};
                default -> new String[0];
            };
            controller.submitDonation(donor.getDonorId(), form.decimal("Amount or value ($)"), method,
                    form.checked("Donor also pays the 3% card fee"), details);
        });
        if (saved) showSuccess("Donation added. It is now in the inventory.");
    }
}
