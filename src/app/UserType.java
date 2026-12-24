package app;

/** The four kinds of users. Each one gets its own menu. */
public enum UserType {
    ADMIN("Admin"), DONOR("Donor"), VOLUNTEER("Volunteer"), BENEFICIARY("Beneficiary");

    private final String label;

    UserType(String label) { this.label = label; }

    public String label() { return label; }
}
