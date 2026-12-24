package communication.adapter;

import java.util.List;

/**
 * DESIGN PATTERN: Adapter (Adaptee). Simulated social media platform SDK with an incompatible API.
 * Expects (accountHandle, caption, hashtags) and returns a post reference ID (or null on failure).
 */
public class SocialMediaApi {
    private final String platformName;
    private int postCounter = 1000;

    public SocialMediaApi(String platformName) {
        this.platformName = platformName;
    }

    public String publishPost(String accountHandle, String caption, List<String> hashtags) {
        if (caption == null || caption.isBlank()) {
            return null;
        }
        String handle = (accountHandle == null || accountHandle.isBlank()) ? "@ngo_official" : accountHandle;
        String tags = (hashtags == null || hashtags.isEmpty()) ? "" : " " + String.join(" ", hashtags);
        String postId = platformName.toUpperCase() + "-POST-" + (postCounter++);
        System.out.println("[Social " + platformName + "] " + handle + " published " + postId
                + ": " + caption + tags);
        return postId;
    }

    public String getPlatformName() {
        return platformName;
    }
}
