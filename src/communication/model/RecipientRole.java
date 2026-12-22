package communication.model;

/** Roles that can send or receive messages in the Communication Module. */
public enum RecipientRole {
    DONOR("Donor"),
    VOLUNTEER("Volunteer"),
    BENEFICIARY("Beneficiary"),
    ORGANIZATION("Organization"),
    PUBLIC("Public (Social Media)");

    private final String displayName;

    RecipientRole(String displayName) {
        this.displayName = displayName;
    }

    public String accountKey(int id) { return name() + ":" + id; }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
