package facade;

import beneficiary.model.AssistanceRequest;
import beneficiary.service.BeneficiaryService;
import communication.model.MessageStatus;
import communication.service.CommunicationService;
import donation.proxy.DonationAccess;
import event.service.EventService;
import volunteer.model.ApprovalStatus;
import volunteer.service.VolunteerService;

/**
 * DESIGN PATTERN: Facade. One simple object in front of the five module services.
 * The dashboard screen asks the facade and never talks to the services directly.
 */
public final class AdminDashboardFacade {
    private final DonationAccess donations;
    private final BeneficiaryService beneficiaries;
    private final VolunteerService volunteers;
    private final EventService events;
    private final CommunicationService communication;

    public AdminDashboardFacade(DonationAccess donations, BeneficiaryService beneficiaries,
                                VolunteerService volunteers, EventService events,
                                CommunicationService communication) {
        this.donations = donations;
        this.beneficiaries = beneficiaries;
        this.volunteers = volunteers;
        this.events = events;
        this.communication = communication;
    }

    public long completedDonations() {
        return donations.listDonations().stream().filter(d -> "COMPLETED".equals(d.getStatus())).count();
    }

    public long openRequests() {
        return beneficiaries.listRequests().stream().filter(AssistanceRequest::isOpen).count();
    }

    public long hoursWaitingForApproval() {
        return volunteers.getAllHourRecords().stream()
                .filter(h -> h.getApprovalStatus() == ApprovalStatus.PENDING).count();
    }

    public long eventsOpenForSignUp() {
        return events.events().stream().filter(e -> e.open() && events.remaining(e) > 0).count();
    }

    public long failedMessages() {
        return communication.listMessages().stream().filter(m -> m.getStatus() == MessageStatus.FAILED).count();
    }
}
