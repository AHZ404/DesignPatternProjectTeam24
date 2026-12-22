import database.JsonRepository;
import donation.controller.DonationController;
import donation.model.CashPayment;
import donation.service.DonationProxy;
import donation.service.DonationService;
import donation.view.DonationPanel;
import java.nio.file.Files;
import javax.swing.SwingUtilities;

public class DonationProxyTest {
    private static void denied(Runnable operation) {
        try {
            operation.run();
            throw new AssertionError("Expected access to be denied.");
        } catch (SecurityException expected) {
            System.out.println("Correctly blocked: " + expected.getMessage());
        }
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Unexpected result.");
    }

    public static void main(String[] args) throws Exception {
        var temp = Files.createTempDirectory("proxy-demo-");
        System.setProperty("team24.data", temp.toString());
        try {
            var service = new DonationService(JsonRepository.getInstance());
            var admin = new DonationController(DonationProxy.forAdmin(service));
            int a = admin.addDonor("Alice", "a@example.org", "", "A").getDonorId();
            int b = admin.addDonor("Bob", "b@example.org", "", "B").getDonorId();
            var alice = new DonationController(DonationProxy.forDonor(service, a));

            // Create Bob's donation first to show why donation ID cannot stand in for donor ID.
            int other = admin.recordDonation(b, 20, new CashPayment()).getDonationId();
            int own = alice.recordDonation(a, 15, new CashPayment()).getDonationId();
            check(admin.listDonations().size() == 2 && admin.listDonors().size() == 2);
            check(alice.listDonations().size() == 1 && alice.listDonors().size() == 1);
            check(alice.generateReceipt(own).contains("Alice"));
            check(alice.generateTaxSummary(a, 2026).contains("Alice"));
            denied(() -> alice.generateReceipt(other));
            denied(() -> alice.generateTaxSummary(b, 2026));
            denied(() -> alice.recordDonation(b, 50, new CashPayment()));
            denied(() -> alice.deleteDonation(own));
            denied(() -> alice.updateDonor(b, "Changed", "", "", ""));
            denied(() -> alice.deleteDonor(b));
            denied(() -> alice.addDonor("New", "", "", ""));
            check(admin.generateReceipt(other).contains("Bob"));
            check(admin.listDonations().size() == 2);
            SwingUtilities.invokeAndWait(() -> {
                new DonationPanel(admin);
                new DonationPanel(alice, a);
            });
            admin.deleteDonation(own);
            check(alice.listDonations().isEmpty() && admin.listDonations().size() == 1);
            alice.updateDonor(a, "Alice Smith", "", "", "A");
            check(alice.listDonors().get(0).getName().equals("Alice Smith"));
            alice.deleteDonor(a);
            check(admin.listDonors().size() == 1);
            System.out.println("Donation proxy checks passed.");
        } finally {
            Files.deleteIfExists(temp.resolve("database.json"));
            Files.deleteIfExists(temp);
        }
    }
}
