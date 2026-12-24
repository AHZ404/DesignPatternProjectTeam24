package communication.factory;

import communication.adapter.CommunicationChannel;
import communication.adapter.EmailChannelAdapter;
import communication.adapter.SmsChannelAdapter;
import communication.adapter.SmsGatewayApi;
import communication.adapter.SmtpEmailClient;
import communication.adapter.SocialMediaApi;
import communication.adapter.SocialMediaChannelAdapter;
import communication.model.ChannelType;

/** DESIGN PATTERN: Factory. Returns the right channel adapter for the chosen channel type. */
public class CommunicationChannelFactory {
    private final SmtpEmailClient emailClient = new SmtpEmailClient("smtp.ngo-org.local");
    private final SmsGatewayApi smsGateway = new SmsGatewayApi("TwilioSim");
    private final SocialMediaApi socialMedia = new SocialMediaApi("CommunitySocial");

    public CommunicationChannel createChannel(ChannelType type) {
        return switch (type) {
            case EMAIL        -> new EmailChannelAdapter(emailClient);
            case SMS          -> new SmsChannelAdapter(smsGateway);
            case SOCIAL_MEDIA -> new SocialMediaChannelAdapter(socialMedia);
        };
    }
}
