package communication.adapter;

/**
 * DESIGN PATTERN: Adapter (Adaptee). Simulated third-party SMS gateway API with an incompatible API.
 * Expects (phoneNumber, textBody) and returns an HTTP-like integer status code (200 = success).
 */
public class SmsGatewayApi {
    private final String providerName;

    public SmsGatewayApi(String providerName) {
        this.providerName = providerName;
    }

    public int pushTextMessage(String phoneNumber, String textBody) {
        if (phoneNumber == null || !phoneNumber.matches("[+]?[0-9() .-]*[0-9][0-9() .-]*")) {
            return 400;
        }
        System.out.println("[SMS " + providerName + "] To: " + phoneNumber + " | Text: " + textBody);
        return 200;
    }

    public String getProviderName() {
        return providerName;
    }
}
