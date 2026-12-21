package communication.adapter;

import communication.model.ChannelType;

/**
 * Target interface in the Adapter pattern.
 * Every external communication provider (Email, SMS, Social Media) is adapted to this contract.
 */
public interface CommunicationChannel {
    boolean send(String recipient, String subject, String body);
    ChannelType getChannelType();
    String getChannelName();
    String getLastResponse();
}
