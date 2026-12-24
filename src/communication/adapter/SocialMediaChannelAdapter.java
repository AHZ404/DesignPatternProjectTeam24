package communication.adapter;

import java.util.List;
import java.util.Objects;

/** DESIGN PATTERN: Adapter (Adapter). Makes SocialMediaApi usable as a CommunicationChannel. */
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
    public String getLastResponse() {
        return lastResponse;
    }
}
