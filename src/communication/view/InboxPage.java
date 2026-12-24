package communication.view;

import communication.controller.CommunicationController;
import communication.model.ChannelType;
import communication.model.Message;
import communication.model.RecipientContact;
import communication.model.RecipientRole;
import ui.FormDialog;
import ui.ListPage;

import java.util.List;

/** Donors, volunteers and beneficiaries: their own messages, public posts, and a way to contact the organization. */
public final class InboxPage extends ListPage<Message> {
    private final CommunicationController controller;
    private final RecipientRole role;
    private final int userId;

    public InboxPage(CommunicationController controller, RecipientRole role, int userId) {
        super("Messages", "Messages to and from the organization, and its public posts.", "You have no messages yet.",
                "From", "To", "Channel", "Subject", "Date");
        this.controller = controller;
        this.role = role;
        this.userId = userId;
        mainButton("+ Contact the organization", this::contact);
        rowButton("Read", "Show the whole message", m -> true, m -> showText("Message", MessagesPage.describe(m)));
    }

    private RecipientContact me() {
        return controller.listRecipients(role).stream().filter(p -> p.getId() == userId).findFirst().orElseThrow();
    }

    @Override protected List<Message> items() {
        RecipientContact person = me();
        String contact = person.getEmail().isBlank() ? person.getPhone() : person.getEmail();
        return controller.listMessagesForUser(role, userId, contact);
    }
    @Override protected Object id(Message m) { return m.getMessageId(); }
    @Override protected Object[] row(Message m) {
        return new Object[]{m.getSenderName(), m.getRecipientName(), m.getChannel(), m.getSubject(), m.getSentAt()};
    }

    private void contact() {
        RecipientContact organization = controller.listRecipients(RecipientRole.ORGANIZATION).get(0);
        FormDialog form = new FormDialog("Contact the organization")
                .choice("Send by", List.of(ChannelType.EMAIL, ChannelType.SMS)).text("Subject", "").longText("Message");
        boolean saved = form.show(this, "Send", () -> {
            ChannelType channel = form.chosen("Send by");
            controller.sendMessage(me().getName(), organization.getName(), organization.getContactFor(channel),
                    RecipientRole.ORGANIZATION, channel, form.get("Subject"), form.required("Message"), role.accountKey(userId));
        });
        if (saved) showSuccess("Message sent to the organization.");
    }
}
