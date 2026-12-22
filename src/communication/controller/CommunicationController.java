package communication.controller;

import communication.model.*;
import communication.service.CommunicationService;

import java.util.List;
import java.util.Objects;

// MVC Controller for the Communication Module: delegates UI actions to CommunicationService.
public final class CommunicationController {
    private final CommunicationService service;

    public CommunicationController(CommunicationService service) {
        this.service = Objects.requireNonNull(service);
    }

    public Message sendMessage(String senderName,
                               String recipientName,
                               String recipientContact,
                               RecipientRole recipientRole,
                               ChannelType channelType,
                               String subject,
                               String body, String inboxKey) {
        return service.sendMessage(senderName, recipientName, recipientContact, recipientRole, channelType, subject, body, inboxKey);
    }

    public List<Message> broadcastToRole(String senderName,
                                         RecipientRole role,
                                         ChannelType channelType,
                                         String subject,
                                         String body) {
        return service.broadcastToRole(senderName, role, channelType, subject, body);
    }

    public Message postOutreach(String senderName, String accountHandle, String title, String content) {
        return service.postOutreach(senderName, accountHandle, title, content);
    }

    public List<RecipientContact> listRecipients(RecipientRole role) {
        return service.listRecipients(role);
    }

    public List<Message> listMessages() {
        return service.listMessages();
    }

    public List<Message> listMessagesFiltered(RecipientRole roleFilter, ChannelType channelFilter, String keyword) {
        return service.listMessagesFiltered(roleFilter, channelFilter, keyword);
    }

    public List<Message> listMessagesForUser(RecipientRole role, int userId, String userContact) {
        return service.listMessagesForUser(role, userId, userContact);
    }

    public void deleteMessage(int messageId) {
        service.deleteMessage(messageId);
    }
}
