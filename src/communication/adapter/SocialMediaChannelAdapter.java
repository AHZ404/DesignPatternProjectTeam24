package communication.adapter;

import communication.model.ChannelType;
import java.util.List;
import java.util.Objects;

/** Adapter #3: Adapts SocialMediaApi to the unified CommunicationChannel interface. */
public class SocialMediaChannelAdapter implements CommunicationChannel {
    private final SocialMediaApi socialApi;
    private String lastResponse = "";

    public SocialMediaChannelAdapter(SocialMediaApi socialApi) {
        this.socialApi = Objects.requireNonNull(socialApi);
    }

    @Override
    public boolean send(String recipient, String subject, String body) {
        String caption = (subject == null || subject.isBlank())
                ? (body == null ? "" : body.trim())
                : subject.trim() + " — " + (body == null ? "" : body.trim());
        String postId = socialApi.publishPost(recipient, caption, List.of("#NonProfit", "#Outreach", "#Community"));
        boolean success = postId != null && !postId.isBlank();
        this.lastResponse = success
                ? "OK: Published " + postId + " on " + socialApi.getPlatformName()
                : "ERR: Social media post caption cannot be empty";
        return success;
    }

    @Override
    public ChannelType getChannelType() {
        return ChannelType.SOCIAL_MEDIA;
    }

    @Override
    public String getChannelName() {
        return "Social Media (API Adapter)";
    }

    @Override
    public String getLastResponse() {
        return lastResponse;
    }
}
