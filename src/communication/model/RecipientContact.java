package communication.model;

/** Lightweight value object representing a selectable recipient across modules. */
public class RecipientContact {
    private final int id;
    private final String name;
    private final String email;
    private final String phone;
    private final RecipientRole role;

    public RecipientContact(int id, String name, String email, String phone, RecipientRole role) {
        this.id = id;
        this.name = name != null ? name : "";
        this.email = email != null ? email : "";
        this.phone = phone != null ? phone : "";
        this.role = role;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public RecipientRole getRole() { return role; }

    /** Picks the best contact string for the requested communication channel. */
    public String getContactFor(ChannelType channel) {
        if (channel == ChannelType.SMS) {
            return !phone.isBlank() ? phone : email;
        }
        if (channel == ChannelType.SOCIAL_MEDIA) {
            return "@" + name.toLowerCase().replaceAll("[^a-z0-9]+", "_");
        }
        return !email.isBlank() ? email : phone;
    }

    @Override
    public String toString() {
        String contact = !email.isBlank() ? email : phone;
        return id + " - " + name + (contact.isBlank() ? "" : " (" + contact + ")");
    }
}
