package communication.adapter;

import communication.model.ChannelType;
import communication.model.RecipientRole;
import communication.service.CommunicationService;
import volunteer.model.Volunteer;
import volunteer.service.VolunteerNotifier;

import java.util.Objects;

/**
 * Bonus Adapter: Bridges the existing VolunteerNotifier interface (used by VolunteerService)
 * to the new CommunicationService without modifying VolunteerService.
 */
public class VolunteerNotifierAdapter implements VolunteerNotifier {
    private final CommunicationService communicationService;
    private final ChannelType defaultChannel;

    public VolunteerNotifierAdapter(CommunicationService communicationService) {
        this(communicationService, ChannelType.EMAIL);
    }

    public VolunteerNotifierAdapter(CommunicationService communicationService, ChannelType defaultChannel) {
        this.communicationService = Objects.requireNonNull(communicationService);
        this.defaultChannel = Objects.requireNonNull(defaultChannel);
    }

    @Override
    public void notify(Volunteer recipient, String subject, String message) {
        if (recipient == null) return;
        String contact = defaultChannel == ChannelType.SMS && recipient.getPhone() != null && !recipient.getPhone().isBlank()
                ? recipient.getPhone()
                : recipient.getEmail();
        communicationService.sendMessage(
                "Volunteer System",
                recipient.getName(),
                contact,
                RecipientRole.VOLUNTEER,
                defaultChannel,
                subject,
                message, RecipientRole.VOLUNTEER.accountKey(recipient.getUserId())
        );
    }
}
