package communication.adapter;

import java.util.Objects;

/** DESIGN PATTERN: Adapter (Adapter). Makes SmsGatewayApi usable as a CommunicationChannel. */
public class SmsChannelAdapter implements CommunicationChannel {
    private static final int MAX_SMS_LENGTH = 160;
    private final SmsGatewayApi smsGateway;
    private String lastResponse = "";

    public SmsChannelAdapter(SmsGatewayApi smsGateway) {
        this.smsGateway = Objects.requireNonNull(smsGateway);
    }

    @Override
    public boolean send(String recipient, String subject, String body) {
        String prefix = (subject == null || subject.isBlank()) ? "" : subject.trim() + ": ";
        String text = prefix + (body == null ? "" : body.trim());
        if (text.length() > MAX_SMS_LENGTH) {
            text = text.substring(0, MAX_SMS_LENGTH - 3) + "...";
        }
        int statusCode = smsGateway.pushTextMessage(recipient, text);
        boolean success = statusCode == 200;
        this.lastResponse = success
                ? "OK (" + statusCode + "): SMS sent via " + smsGateway.getProviderName()
                : "ERR (" + statusCode + "): SMS rejected by " + smsGateway.getProviderName();
        return success;
    }

    @Override
    public String getLastResponse() {
        return lastResponse;
    }
}
