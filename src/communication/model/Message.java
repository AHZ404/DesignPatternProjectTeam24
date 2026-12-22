package communication.model;

import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

/** Persistent communication log entry stored in JsonRepository (Database.messages). */
public class Message implements Serializable {
    private static final long serialVersionUID = 1L;

    private int messageId;
    // The personal inbox that owns this entry, including inquiries sent to the admin.
    private String inboxKey;
    public String getInboxKey() { return inboxKey; }
    public void setInboxKey(String inboxKey) { this.inboxKey = inboxKey; }
    private String senderName;
    private String recipientName;
    private String recipientContact;
    private RecipientRole recipientRole;
    private ChannelType channel;
    private String subject;
    private String body;
    private MessageStatus status;
    private Date sentAt;
    private String providerResponse;

    public Message() { }

    public Message(int messageId,
                   String senderName,
                   String recipientName,
                   String recipientContact,
                   RecipientRole recipientRole,
                   ChannelType channel,
                   String subject,
                   String body,
                   MessageStatus status,
                   Date sentAt,
                   String providerResponse) {
        this.messageId = messageId;
        this.senderName = senderName;
        this.recipientName = recipientName;
        this.recipientContact = recipientContact;
        this.recipientRole = recipientRole;
        this.channel = channel;
        this.subject = subject;
        this.body = body;
        this.status = status;
        this.sentAt = sentAt;
        this.providerResponse = providerResponse;
    }

    public int getMessageId() { return messageId; }
    public void setMessageId(int messageId) { this.messageId = messageId; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getRecipientContact() { return recipientContact; }
    public void setRecipientContact(String recipientContact) { this.recipientContact = recipientContact; }

    public RecipientRole getRecipientRole() { return recipientRole; }
    public void setRecipientRole(RecipientRole recipientRole) { this.recipientRole = recipientRole; }

    public ChannelType getChannel() { return channel; }
    public void setChannel(ChannelType channel) { this.channel = channel; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public MessageStatus getStatus() { return status; }
    public void setStatus(MessageStatus status) { this.status = status; }

    public Date getSentAt() { return sentAt; }
    public void setSentAt(Date sentAt) { this.sentAt = sentAt; }

    public String getProviderResponse() { return providerResponse; }
    public void setProviderResponse(String providerResponse) { this.providerResponse = providerResponse; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Message)) return false;
        Message message = (Message) o;
        return messageId == message.messageId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(messageId);
    }

    @Override
    public String toString() {
        return "#" + messageId + " [" + channel + "] " + subject + " -> " + recipientName;
    }
}
