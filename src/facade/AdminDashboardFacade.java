package facade;

import beneficiary.model.AssistanceRequest;
import beneficiary.service.BeneficiaryService;
import communication.model.MessageStatus;
import communication.service.CommunicationService;
import donation.service.DonationAccess;
import volunteer.model.ApprovalStatus;
import volunteer.service.VolunteerService;

public final class AdminDashboardFacade {
    private final DonationAccess donations;
    private final BeneficiaryService beneficiaries;
    private final VolunteerService volunteers;
    private final CommunicationService communication;

    public AdminDashboardFacade(DonationAccess donations,
                                BeneficiaryService beneficiaries,
                                VolunteerService volunteers,
                                CommunicationService communication) {
        this.donations = donations;
        this.beneficiaries = beneficiaries;
        this.volunteers = volunteers;
        this.communication = communication;
    }

    public String getSummary() {
        long completed = donations.listDonations().stream()
                .filter(d -> "COMPLETED".equals(d.getStatus()))
                .count();

        long open = beneficiaries.listRequests().stream()
                .filter(r -> r.getStatus() == AssistanceRequest.Status.PENDING
                        || r.getStatus() == AssistanceRequest.Status.IN_PROGRESS)
                .count();

        long pending = volunteers.getAllHourRecords().stream()
                .filter(h -> h.getApprovalStatus() == ApprovalStatus.PENDING)
                .count();

        long failed = communication.listMessages().stream()
                .filter(m -> m.getStatus() == MessageStatus.FAILED)
                .count();

        return "Completed donations: " + completed
                + "\nOpen assistance requests: " + open
                + "\nHour records awaiting approval: " + pending
                + "\nFailed messages: " + failed;
    }
}