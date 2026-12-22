import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import beneficiary.service.BeneficiaryService;
import beneficiary.view.BeneficiaryPanel;

import database.DatabaseObserver;
import database.JsonRepository;

import donation.controller.DonationController;
import donation.model.*;
import donation.service.DonationService;
import donation.service.DonationProxy;
import donation.view.DonationPanel;

import user.model.EventCoordinator;

import volunteer.controller.VolunteerController;
import volunteer.model.Volunteer;
import volunteer.service.ConsoleVolunteerNotifier;
import volunteer.service.JsonVolunteerRepository;
import volunteer.service.VolunteerService;
import volunteer.service.VolunteerTaskFactory;
import volunteer.view.VolunteerPanel;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Main {

    private static final String ADMIN = "Admin";

    private static final String DONOR = "Donor";

    private static final String VOLUNTEER = "Volunteer";

    private static final String BENEFICIARY = "Beneficiary";

    private static final String ADMIN_PASSWORD = "admin";

    private static final String NEW_ACCOUNT =
            "+ Create new account";

    private static BeneficiaryService beneficiaryService;

    private static DonationService donationService;

    private static VolunteerService volunteerService;

    public static void main(String[] args) {

        // Donation Strategy demonstration

        if (args.length > 0
                && "--donation-demo".equals(args[0])) {

            Donation donation = new Donation(
                    1,
                    101,
                    150.00,
                    new Date(),
                    "COMPLETED",
                    new CreditCardPayment("CC-99812")
            );

            donation.processDonation();

            donation.setPaymentStrategy(
                    new CashPayment()
            );

            donation.processDonation();

            return;
        }

        if (GraphicsEnvironment.isHeadless()) {

            System.err.println(
                    "Graphical interface unavailable. "
                            + "Run with --donation-demo, "
                            + "or use a desktop Java installation."
            );

            return;
        }

        SwingUtilities.invokeLater(() -> {

            try {

                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName()
                );

            } catch (Exception ignored) {
            }

            try {

                // Singleton Pattern
                JsonRepository jsonDb =
                        JsonRepository.getInstance();

                // Beneficiary Service
                beneficiaryService =
                        new BeneficiaryService(jsonDb);

                // Real Subject for Protection Proxy
                donationService =
                        new DonationService(jsonDb);

                // Volunteer Service
                volunteerService =
                        new VolunteerService(
                                new JsonVolunteerRepository(jsonDb),
                                new VolunteerTaskFactory(),
                                new ConsoleVolunteerNotifier()
                        );

            } catch (RuntimeException ex) {

                JOptionPane.showMessageDialog(
                        null,
                        "Cannot load JSON database: "
                                + ex.getMessage(),
                        "Database Storage Error",
                        JOptionPane.ERROR_MESSAGE
                );

                return;
            }

            showLogin();
        });
    }

    // LOGIN SCREEN

    private static void showLogin() {

        while (true) {

            JComboBox<String> roleBox =
                    new JComboBox<>(
                            new String[]{
                                    ADMIN,
                                    DONOR,
                                    VOLUNTEER,
                                    BENEFICIARY
                            }
                    );

            JPanel form = new JPanel(
                    new GridLayout(0, 1, 6, 6)
            );

            form.add(new JLabel("Log in as:"));

            form.add(roleBox);

            if (JOptionPane.showConfirmDialog(
                    null,
                    form,
                    "Login",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            ) != JOptionPane.OK_OPTION) {

                System.exit(0);
            }

            String role =
                    (String) roleBox.getSelectedItem();

            try {

                // ADMIN LOGIN

                if (ADMIN.equals(role)) {

                    JPasswordField password =
                            new JPasswordField(15);

                    if (JOptionPane.showConfirmDialog(
                            null,
                            password,
                            "Admin password",
                            JOptionPane.OK_CANCEL_OPTION,
                            JOptionPane.PLAIN_MESSAGE
                    ) != JOptionPane.OK_OPTION) {

                        continue;
                    }

                    if (!ADMIN_PASSWORD.equals(
                            new String(password.getPassword())
                    )) {

                        JOptionPane.showMessageDialog(
                                null,
                                "Wrong password",
                                "Login",
                                JOptionPane.ERROR_MESSAGE
                        );

                        continue;
                    }

                    openWindow(
                            role,
                            0,
                            "Administrator"
                    );

                    return;
                }

                // OTHER USER TYPES

                Integer id = chooseAccount(role);

                if (id != null) {

                    openWindow(
                            role,
                            id,
                            role + " #" + id
                    );

                    return;
                }

            } catch (RuntimeException ex) {

                JOptionPane.showMessageDialog(
                        null,
                        ex.getMessage(),
                        "Login",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    // ACCOUNT SELECTION AND REGISTRATION

    private static Integer chooseAccount(String role) {

        List<Object> accounts = new ArrayList<>();

        accounts.add(NEW_ACCOUNT);

        if (DONOR.equals(role)) {

            accounts.addAll(
                    donationService.listDonors()
            );
        }

        if (VOLUNTEER.equals(role)) {

            accounts.addAll(
                    volunteerService.getAllVolunteers()
            );
        }

        if (BENEFICIARY.equals(role)) {

            accounts.addAll(
                    beneficiaryService.listBeneficiaries("")
            );
        }

        Object picked = JOptionPane.showInputDialog(
                null,
                "Choose your account",
                role + " login",
                JOptionPane.QUESTION_MESSAGE,
                null,
                accounts.toArray(),
                accounts.get(accounts.size() > 1 ? 1 : 0)
        );

        if (picked == null) {
            return null;
        }

        if (picked instanceof Donor donor) {

            return donor.getDonorId();
        }

        if (picked instanceof Volunteer volunteer) {

            if (!volunteer.isActive()) {

                throw new IllegalStateException(
                        "Ask an administrator to reactivate your account."
                );
            }

            return volunteer.getUserId();
        }

        if (picked instanceof Beneficiary beneficiary) {

            return beneficiary.getId();
        }

        // CREATE NEW ACCOUNT

        String third = DONOR.equals(role)
                ? "Tax ID"
                : VOLUNTEER.equals(role)
                ? "Phone"
                : "Address";

        String second = BENEFICIARY.equals(role)
                ? "Contact"
                : "Email";

        JTextField name = new JTextField(20);

        JTextField f2 = new JTextField(20);

        JTextField f3 = new JTextField(20);

        JPanel form = new JPanel(
                new GridLayout(0, 2, 8, 8)
        );

        form.add(new JLabel("Name"));
        form.add(name);

        form.add(new JLabel(second));
        form.add(f2);

        form.add(new JLabel(third));
        form.add(f3);

        if (JOptionPane.showConfirmDialog(
                null,
                form,
                "New " + role,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        ) != JOptionPane.OK_OPTION) {

            return null;
        }

        if (DONOR.equals(role)) {

            return donationService.addDonor(
                    name.getText(),
                    f2.getText(),
                    "",
                    f3.getText()
            ).getDonorId();
        }

        if (VOLUNTEER.equals(role)) {

            return volunteerService.registerVolunteer(
                    name.getText(),
                    f2.getText(),
                    f3.getText(),
                    List.of()
            ).getUserId();
        }

        return beneficiaryService.register(
                name.getText(),
                f2.getText(),
                f3.getText()
        ).getId();
    }

    // BUILD THE WINDOW FOR EACH USER TYPE

    private static void openWindow(
            String role,
            int id,
            String who) {

        JFrame window = new JFrame(
                "Non-Profit Organization Management System  |  "
                        + who
        );

        window.setDefaultCloseOperation(
                JFrame.EXIT_ON_CLOSE
        );

        JComponent content;

        // ADMIN INTERFACE

        if (ADMIN.equals(role)) {

            EventCoordinator coordinator =
                    new EventCoordinator(
                            0,
                            "Administrator",
                            "admin@ngo.org",
                            ""
                    );

            // Protection Proxy: Admin permissions

            DonationProxy adminProxy =
                    DonationProxy.forAdmin(donationService);

            DonationController donationController =
                    new DonationController(adminProxy);

            DonationPanel donationPanel =
                    new DonationPanel(donationController);

            // Beneficiary Management

            BeneficiaryController beneficiaryController =
                    new BeneficiaryController(
                            beneficiaryService
                    );

            BeneficiaryPanel beneficiaryPanel =
                    new BeneficiaryPanel(
                            beneficiaryController
                    );

            // Volunteer Management

            VolunteerController volunteerController =
                    new VolunteerController(
                            volunteerService,
                            coordinator
                    );

            VolunteerPanel volunteerPanel =
                    new VolunteerPanel(
                            volunteerController
                    );

            // Admin tabs

            JTabbedPane tabs = new JTabbedPane();

            tabs.addTab(
                    "Donation Management",
                    donationPanel
            );

            tabs.addTab(
                    "Beneficiary Management",
                    beneficiaryPanel
            );

            tabs.addTab(
                    "Volunteer Management",
                    volunteerPanel
            );

            content = tabs;

            // Observer Pattern

            observe(
                    window,
                    donationPanel,
                    beneficiaryPanel,
                    volunteerPanel
            );

        } else if (DONOR.equals(role)) {

            // DONOR INTERFACE

            // Protection Proxy: Donor permissions

            DonationProxy donorProxy =
                    DonationProxy.forDonor(
                            donationService,
                            id
                    );

            DonationController donationController =
                    new DonationController(donorProxy);

            DonationPanel panel =
                    new DonationPanel(
                            donationController,
                            id
                    );

            content = panel;

            observe(window, panel);

        } else if (VOLUNTEER.equals(role)) {

            // VOLUNTEER INTERFACE

            Volunteer me =
                    volunteerService.getVolunteer(id);

            VolunteerController volunteerController =
                    new VolunteerController(
                            volunteerService,
                            me
                    );

            VolunteerPanel panel =
                    new VolunteerPanel(
                            volunteerController,
                            id
                    );

            content = panel;

            observe(window, panel);

        } else {

            // BENEFICIARY INTERFACE

            BeneficiaryController beneficiaryController =
                    new BeneficiaryController(
                            beneficiaryService
                    );

            BeneficiaryPanel panel =
                    new BeneficiaryPanel(
                            beneficiaryController,
                            id
                    );

            content = panel;

            observe(window, panel);
        }

        // LOGOUT BUTTON

        JButton logout = new JButton("Log out");

        logout.addActionListener(e ->
                window.dispose()
        );

        // Return to login after logout or account deletion

        window.addWindowListener(
                new java.awt.event.WindowAdapter() {

                    @Override
                    public void windowClosed(
                            java.awt.event.WindowEvent e) {

                        SwingUtilities.invokeLater(
                                Main::showLogin
                        );
                    }
                }
        );

        JPanel top = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        top.add(
                new JLabel(
                        "Logged in as " + who + "   "
                )
        );

        top.add(logout);

        window.add(top, BorderLayout.NORTH);

        window.add(content, BorderLayout.CENTER);

        window.setSize(1200, 780);

        window.setLocationRelativeTo(null);

        window.setVisible(true);
    }

    // OBSERVER PATTERN

    private static void observe(
            JFrame window,
            DatabaseObserver... screens) {

        JsonRepository db =
                JsonRepository.getInstance();

        for (DatabaseObserver screen : screens) {

            db.registerObserver(screen);
        }

        window.addWindowListener(
                new java.awt.event.WindowAdapter() {

                    @Override
                    public void windowClosed(
                            java.awt.event.WindowEvent e) {

                        for (DatabaseObserver screen : screens) {

                            db.removeObserver(screen);
                        }
                    }
                }
        );
    }
}