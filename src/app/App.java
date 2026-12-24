package app;

import beneficiary.controller.BeneficiaryController;
import beneficiary.model.Beneficiary;
import beneficiary.service.BeneficiaryService;
import beneficiary.view.BeneficiariesPage;
import beneficiary.view.BeneficiaryProfilePage;
import beneficiary.view.HelpGivenPage;
import beneficiary.view.ImpactPage;
import beneficiary.view.InventoryPage;
import beneficiary.view.NeedsPage;
import beneficiary.view.RequestsPage;
import communication.controller.CommunicationController;
import communication.model.RecipientRole;
import communication.service.CommunicationService;
import communication.view.InboxPage;
import communication.view.MessagesPage;
import database.JsonRepository;
import donation.controller.DonationController;
import donation.model.Donor;
import donation.proxy.DonationProxy;
import donation.service.DonationService;
import donation.view.DonationsPage;
import donation.view.DonorProfilePage;
import donation.view.DonorsPage;
import event.controller.EventController;
import event.service.EventService;
import event.view.EventsPage;
import event.view.TicketsPage;
import facade.AdminDashboardFacade;
import ui.FormDialog;
import user.model.EventCoordinator;
import volunteer.controller.VolunteerController;
import volunteer.factory.VolunteerTaskFactory;
import volunteer.model.Volunteer;
import volunteer.service.VolunteerRepository;
import volunteer.service.VolunteerService;
import volunteer.view.AssignmentsPage;
import volunteer.view.AvailabilityPage;
import volunteer.view.CertificatesPage;
import volunteer.view.HoursPage;
import volunteer.view.SkillsPage;
import volunteer.view.TasksPage;
import volunteer.view.VolunteerProfilePage;
import volunteer.view.VolunteersPage;

import java.awt.Component;
import java.util.List;

/** Creates the services once, and builds the right window for each kind of user. */
public final class App {
    private static final String ADMIN_PASSWORD = "admin";

    private final JsonRepository db = JsonRepository.getInstance(); // Singleton
    private final DonationService donations = new DonationService(db);
    private final BeneficiaryService beneficiaries = new BeneficiaryService(db);
    private final CommunicationService communication = new CommunicationService(db);
    private final VolunteerService volunteers = new VolunteerService(
            new VolunteerRepository(db), new VolunteerTaskFactory(), communication);

    public void showLogin() { new LoginWindow(this).setVisible(true); }

    private MainWindow window(String name, String role) { return new MainWindow(name, role, this::showLogin); }

    // ---- Accounts ----

    List<?> accountsOf(UserType type) {
        return switch (type) {
            case ADMIN -> List.of();
            case DONOR -> donations.listDonors();
            case VOLUNTEER -> volunteers.getAllVolunteers();
            case BENEFICIARY -> beneficiaries.listBeneficiaries("");
        };
    }

    /** Returns the new account, or null when the user cancelled. */
    Object createAccount(Component parent, UserType type) {
        String contact = type == UserType.BENEFICIARY ? "Phone or email" : "Email";
        String extra = type == UserType.BENEFICIARY ? "Address" : "Phone";
        FormDialog form = new FormDialog("New " + type.label().toLowerCase() + " account")
                .text("Name", "").text(contact, "").text(extra, "");
        if (type == UserType.DONOR) form.text("Tax ID", "");

        Object[] account = new Object[1];
        form.show(parent, "Create account", () -> account[0] = switch (type) {
            case DONOR -> donations.addDonor(form.required("Name"), form.required(contact), form.get(extra), form.get("Tax ID"));
            case VOLUNTEER -> volunteers.registerVolunteer(form.required("Name"), form.required(contact), form.get(extra), List.of());
            case BENEFICIARY -> beneficiaries.register(form.required("Name"), form.required(contact), form.get(extra));
            case ADMIN -> throw new IllegalStateException("Admin accounts cannot be created here.");
        });
        return account[0];
    }

    void openAccount(Object account) {
        if (account instanceof Donor donor) openDonor(donor.getDonorId(), donor.getName());
        if (account instanceof Volunteer volunteer) openVolunteer(volunteer);
        if (account instanceof Beneficiary beneficiary) openBeneficiary(beneficiary.getId(), beneficiary.getName());
    }

    // ---- One window for each kind of user ----

    MainWindow openAdmin(String password) {
        if (!ADMIN_PASSWORD.equals(password)) throw new IllegalArgumentException("Wrong password.");

        DonationProxy proxy = DonationProxy.forAdmin(donations); // Proxy: full access
        EventService events = new EventService(db, communication, RecipientRole.ORGANIZATION, 0);
        AdminDashboardFacade facade = new AdminDashboardFacade(proxy, beneficiaries, volunteers, events, communication);

        DonationController donation = new DonationController(proxy);
        BeneficiaryController beneficiary = new BeneficiaryController(beneficiaries);
        EventController event = new EventController(events);
        VolunteerController volunteer = new VolunteerController(volunteers,
                new EventCoordinator(0, "Administrator", "admin@ngo.org", ""));

        MainWindow window = window("Administrator", "Admin");
        window.page(new DashboardPage(facade, window::open))
                .section("Donations").page(new DonorsPage(donation)).page(new DonationsPage(donation, true))
                .section("Beneficiaries").page(new BeneficiariesPage(beneficiary)).page(new NeedsPage(beneficiary, null))
                .page(new RequestsPage(beneficiary, null)).page(new InventoryPage(beneficiary))
                .page(new HelpGivenPage(beneficiary)).page(new ImpactPage(beneficiary))
                .section("Volunteers").page(new VolunteersPage(volunteer)).page(new TasksPage(volunteer))
                .page(new AssignmentsPage(volunteer, null)).page(new HoursPage(volunteer, null))
                .page(new CertificatesPage(volunteer, null))
                .section("Events").page(new EventsPage(event, true)).page(new TicketsPage(event, true))
                .section("Communication").page(new MessagesPage(new CommunicationController(communication)));
        window.start();
        return window;
    }

    MainWindow openDonor(int id, String name) {
        DonationController donation = new DonationController(DonationProxy.forDonor(donations, id)); // Proxy: own data only
        MainWindow window = window(name, "Donor");
        window.page(new DonationsPage(donation, false));
        addCommonPages(window, RecipientRole.DONOR, id);
        window.page(new DonorProfilePage(donation, id, window::closeAfter)).start();
        return window;
    }

    MainWindow openVolunteer(Volunteer me) {
        if (!me.isActive()) throw new IllegalStateException("This account is not active. Ask an admin to activate it.");
        int id = me.getUserId();
        VolunteerController volunteer = new VolunteerController(volunteers, me);
        MainWindow window = window(me.getName(), "Volunteer");
        window.page(new AssignmentsPage(volunteer, id)).page(new HoursPage(volunteer, id))
                .page(new CertificatesPage(volunteer, id))
                .page(new SkillsPage(volunteer, id)).page(new AvailabilityPage(volunteer, id));
        addCommonPages(window, RecipientRole.VOLUNTEER, id);
        window.page(new VolunteerProfilePage(volunteer, id)).start();
        return window;
    }

    MainWindow openBeneficiary(int id, String name) {
        BeneficiaryController beneficiary = new BeneficiaryController(beneficiaries, id);
        MainWindow window = window(name, "Beneficiary");
        window.page(new RequestsPage(beneficiary, id)).page(new NeedsPage(beneficiary, id));
        addCommonPages(window, RecipientRole.BENEFICIARY, id);
        window.page(new BeneficiaryProfilePage(beneficiary, id, window::closeAfter)).start();
        return window;
    }

    private void addCommonPages(MainWindow window, RecipientRole role, int id) {
        EventController event = new EventController(new EventService(db, communication, role, id));
        window.page(new EventsPage(event, false)).page(new TicketsPage(event, false))
                .page(new InboxPage(new CommunicationController(communication), role, id));
    }
}
