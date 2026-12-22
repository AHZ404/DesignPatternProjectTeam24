package communication.service;

import communication.adapter.*;
import communication.model.ChannelType;

/**
 * Factory Pattern: creates and configures the appropriate CommunicationChannel adapter
 * for a given ChannelType, hiding external provider setup from callers.
 */
public class CommunicationChannelFactory {
    private final SmtpEmailClient smtpClient;
    private final SmsGatewayApi smsGateway;
    private final SocialMediaApi socialMediaApi;

    public CommunicationChannelFactory() {
        this(
                new SmtpEmailClient("smtp.ngo-org.local"),
                new SmsGatewayApi("TwilioSim"),
                new SocialMediaApi("CommunitySocial")
        );
    }

    public CommunicationChannelFactory(SmtpEmailClient smtpClient,
                                       SmsGatewayApi smsGateway,
                                       SocialMediaApi socialMediaApi) {
        this.smtpClient = smtpClient;
        this.smsGateway = smsGateway;
        this.socialMediaApi = socialMediaApi;
    }

    public CommunicationChannel createChannel(ChannelType type) {
        if (type == null) {
            throw new IllegalArgumentException("Channel type is required.");
        }
        switch (type) {
            case EMAIL:
                return new EmailChannelAdapter(smtpClient);
            case SMS:
                return new SmsChannelAdapter(smsGateway);
            case SOCIAL_MEDIA:
                return new SocialMediaChannelAdapter(socialMediaApi);
            default:
                throw new IllegalArgumentException("Unsupported communication channel: " + type);
        }
    }
}
