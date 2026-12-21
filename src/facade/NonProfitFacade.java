package facade;

import beneficiary.service.BeneficiaryService;
import database.JsonRepository;
import donation.service.DonationService;
import volunteer.service.ConsoleVolunteerNotifier;
import volunteer.service.JsonVolunteerRepository;
import volunteer.service.VolunteerService;
import volunteer.service.VolunteerTaskFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Facade pattern: one simple class in front of the three modules (Donation, Volunteer, Beneficiary).
 * Main (the client) talks only to this class instead of creating and calling every service itself.
 */
public class NonProfitFacade {
    private DonationService donationService;
    private VolunteerService volunteerService;
    private BeneficiaryService beneficiaryService;

    public NonProfitFacade() {
        JsonRepository db = JsonRepository.getInstance();
        this.donationService = new DonationService(db);
        this.volunteerService = new VolunteerService(
                new JsonVolunteerRepository(db), new VolunteerTaskFactory(), new ConsoleVolunteerNotifier());
        this.beneficiaryService = new BeneficiaryService(db);
    }

    /** Returns the existing accounts of a user type ("Donor", "Volunteer" or "Beneficiary"). */
    public List<Object> getAccounts(String role) {
        List<Object> accounts = new ArrayList<>();
        if ("Donor".equals(role)) accounts.addAll(donationService.listDonors());
        if ("Volunteer".equals(role)) accounts.addAll(volunteerService.getAllVolunteers());
        if ("Beneficiary".equals(role)) accounts.addAll(beneficiaryService.listBeneficiaries(""));
        return accounts;
    }

    /** Creates a new account in the right module and returns its ID. */
    public int createAccount(String role, String name, String field2, String field3) {
        if ("Donor".equals(role)) return donationService.addDonor(name, field2, "", field3).getDonorId();
        if ("Volunteer".equals(role)) return volunteerService.registerVolunteer(name, field2, field3, List.of()).getUserId();
        return beneficiaryService.register(name, field2, field3).getId();
    }

    // The screens still need the services to build their controllers
    public DonationService getDonationService() { return donationService; }
    public VolunteerService getVolunteerService() { return volunteerService; }
    public BeneficiaryService getBeneficiaryService() { return beneficiaryService; }
}
