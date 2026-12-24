package communication.adapter;

/** DESIGN PATTERN: Adapter (Target). The one interface our system uses to send a message through any channel. */
public interface CommunicationChannel {
    boolean send(String recipient, String subject, String body);

    /** What the provider answered to the last send. */
    String getLastResponse();
}
