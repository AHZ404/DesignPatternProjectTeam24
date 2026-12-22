package communication.adapter;

import communication.model.ChannelType;
import java.util.Objects;

/** Adapter #1: Adapts SmtpEmailClient to the unified CommunicationChannel interface. */
public class EmailChannelAdapter implements CommunicationChannel {
    private final SmtpEmailClient smtpClient;
    private String lastResponse = "";

    public EmailChannelAdapter(SmtpEmailClient smtpClient) {
        this.smtpClient = Objects.requireNonNull(smtpClient);
    }

    @Override
    public boolean send(String recipient, String subject, String body) {
        String safeSubject = (subject == null || subject.isBlank()) ? "NGO Notification" : subject.trim();
        String safeBody = body == null ? "" : body.trim();
        String response = smtpClient.dispatchMail(recipient, safeSubject, safeBody);
        this.lastResponse = response;
        return response != null && response.startsWith("OK");
    }

    @Override
    public ChannelType getChannelType() {
        return ChannelType.EMAIL;
    }

    @Override
    public String getChannelName() {
        return "Email (SMTP Adapter)";
    }

    @Override
    public String getLastResponse() {
        return lastResponse;
    }
}
