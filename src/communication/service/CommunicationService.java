package communication.service;

import beneficiary.model.Beneficiary;
import communication.adapter.CommunicationChannel;
import communication.model.*;
import database.JsonRepository;
import donation.model.Donor;
import volunteer.model.Volunteer;

import java.util.*;

/**
 * Facade & Service layer for the Communication Module.
 * Coordinates CommunicationChannelFactory, Adapter implementations, and JsonRepository persistence
 * behind a simple unified API for the MVC controller and other modules.
 */
public class CommunicationService {
    private final JsonRepository repository;
    private final CommunicationChannelFactory channelFactory;

    public CommunicationService(JsonRepository repository) {
        this(repository, new CommunicationChannelFactory());
    }

    public CommunicationService(JsonRepository repository, CommunicationChannelFactory channelFactory) {
        this.repository = Objects.requireNonNull(repository);
        this.channelFactory = Objects.requireNonNull(channelFactory);
    }

    /** Sends a single message through the adapted channel and persists the log entry. */
    public Message sendMessage(String senderName,
                               String recipientName,
                               String recipientContact,
                               RecipientRole recipientRole,
                               ChannelType channelType,
                               String subject,
                               String body) {
        return sendMessage(senderName, recipientName, recipientContact, recipientRole,
                channelType, subject, body, null);
    }

    public Message sendMessage(String senderName, String recipientName, String recipientContact,
                               RecipientRole recipientRole, ChannelType channelType,
                               String subject, String body, String inboxKey) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("Message body cannot be empty.");
        }
        if (recipientContact == null || recipientContact.isBlank()) {
            throw new IllegalArgumentException("Recipient contact/handle is required.");
        }

        String safeSender = (senderName == null || senderName.isBlank()) ? "Organization Admin" : senderName.trim();
        String safeRecipientName = (recipientName == null || recipientName.isBlank()) ? recipientContact.trim() : recipientName.trim();
        RecipientRole safeRole = recipientRole != null ? recipientRole : RecipientRole.ORGANIZATION;
        String safeSubject = (subject == null || subject.isBlank()) ? "General Notification" : subject.trim();
        String safeBody = body.trim();

        CommunicationChannel channel = channelFactory.createChannel(channelType);
        boolean success = channel.send(recipientContact.trim(), safeSubject, safeBody);
        MessageStatus status = success ? MessageStatus.SENT : MessageStatus.FAILED;
        String providerResponse = channel.getLastResponse();

        return repository.update(db -> {
            int id = db.nextMessageId++;
            Message message = new Message(
                    id,
                    safeSender,
                    safeRecipientName,
                    recipientContact.trim(),
                    safeRole,
                    channelType,
                    safeSubject,
                    safeBody,
                    status,
                    new Date(),
                    providerResponse
            );
            message.setInboxKey(inboxKey);
            db.messages.put(id, message);
            return message;
        });
    }

    /** Broadcasts a message to every registered member of a role using the chosen channel adapter. */
    public List<Message> broadcastToRole(String senderName,
                                         RecipientRole role,
                                         ChannelType channelType,
                                         String subject,
                                         String body) {
        List<RecipientContact> recipients = listRecipients(role);
        if (recipients.isEmpty()) {
            throw new IllegalStateException("No registered recipients found for role: " + role);
        }
        List<Message> sent = new ArrayList<>();
        for (RecipientContact recipient : recipients) {
            String contact = recipient.getContactFor(channelType);
            if (!contact.isBlank()) {
                sent.add(sendMessage(senderName, recipient.getName(), contact, role, channelType, subject, body, role.accountKey(recipient.getId())));
            }
        }
        return sent;
    }

    /** Publishes a public outreach announcement through the Social Media adapter. */
    public Message postOutreach(String senderName, String accountHandle, String title, String content) {
        String handle = (accountHandle == null || accountHandle.isBlank()) ? "@ngo_official" : accountHandle.trim();
        return sendMessage(
                senderName,
                "Public Audience",
                handle,
                RecipientRole.PUBLIC,
                ChannelType.SOCIAL_MEDIA,
                title,
                content
        );
    }

    /** Collects selectable recipients from Donors, Volunteers, or Beneficiaries in the shared DB. */
    public List<RecipientContact> listRecipients(RecipientRole role) {
        return repository.read(db -> {
            List<RecipientContact> list = new ArrayList<>();
            if (role == RecipientRole.DONOR) {
                for (Donor d : db.donors.values()) {
                    list.add(new RecipientContact(d.getDonorId(), d.getName(), d.getEmail(), d.getPhone(), RecipientRole.DONOR));
                }
            } else if (role == RecipientRole.VOLUNTEER) {
                for (Volunteer v : db.volunteers.values()) {
                    list.add(new RecipientContact(v.getUserId(), v.getName(), v.getEmail(), v.getPhone(), RecipientRole.VOLUNTEER));
                }
            } else if (role == RecipientRole.BENEFICIARY) {
                for (Beneficiary b : db.beneficiaries.values()) {
                    String contact = b.getContact() != null ? b.getContact() : "";
                    String email = contact.contains("@") ? contact : "";
                    String phone = contact.contains("@") ? "" : contact;
                    list.add(new RecipientContact(b.getId(), b.getName(), email, phone, RecipientRole.BENEFICIARY));
                }
            } else if (role == RecipientRole.ORGANIZATION) {
                list.add(new RecipientContact(0, "Organization Admin", "admin@ngo.org", "+1-555-0100", RecipientRole.ORGANIZATION));
            } else if (role == RecipientRole.PUBLIC) {
                list.add(new RecipientContact(0, "Official Social Account", "@ngo_official", "@ngo_official", RecipientRole.PUBLIC));
            }
            return list;
        });
    }

    public List<Message> listMessages() {
        return repository.read(db -> {
            List<Message> all = new ArrayList<>(db.messages.values());
            Collections.reverse(all);
            return all;
        });
    }

    public List<Message> listMessagesFiltered(RecipientRole roleFilter, ChannelType channelFilter, String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        return repository.read(db -> {
            List<Message> result = new ArrayList<>();
            for (Message m : db.messages.values()) {
                if (roleFilter != null && m.getRecipientRole() != roleFilter) continue;
                if (channelFilter != null && m.getChannel() != channelFilter) continue;
                if (!q.isEmpty()) {
                    String hay = (m.getSenderName() + " " + m.getRecipientName() + " " + m.getRecipientContact()
                            + " " + m.getSubject() + " " + m.getBody()).toLowerCase();
                    if (!hay.contains(q)) continue;
                }
                result.add(m);
            }
            Collections.reverse(result);
            return result;
        });
    }

    public List<Message> listMessagesForUser(RecipientRole role, int userId, String userContact) {
        String key = role.accountKey(userId);
        return repository.read(db -> {
            List<Message> result = new ArrayList<>();
            for (Message message : db.messages.values()) {
                // Older records have no account ID. Never infer ownership from a display name.
                boolean legacyMatch = message.getInboxKey() == null && message.getRecipientRole() == role
                        && userContact != null && !userContact.isBlank()
                        && userContact.trim().equalsIgnoreCase(message.getRecipientContact());
                if (message.getRecipientRole() == RecipientRole.PUBLIC
                        || key.equals(message.getInboxKey()) || legacyMatch)
                    result.add(message);
            }
            Collections.reverse(result);
            return result;
        });
    }

    public void deleteMessage(int messageId) {
        repository.update(db -> {
            if (!db.messages.containsKey(messageId)) {
                throw new IllegalArgumentException("Message not found ID: " + messageId);
            }
            db.messages.remove(messageId);
            return null;
        });
    }
}
