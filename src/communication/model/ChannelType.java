package communication.model;

/** Supported communication channels routed through Adapter implementations. */
public enum ChannelType {
    EMAIL("Email"),
    SMS("SMS"),
    SOCIAL_MEDIA("Social Media");

    private final String displayName;

    ChannelType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
