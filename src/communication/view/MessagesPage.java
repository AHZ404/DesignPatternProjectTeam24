package communication.view;

import communication.controller.CommunicationController;
import communication.model.ChannelType;
import communication.model.Message;
import communication.model.MessageStatus;
import communication.model.RecipientContact;
import communication.model.RecipientRole;
import ui.FormDialog;
import ui.ListPage;
import ui.Theme;

import java.util.ArrayList;
import java.util.List;

/** Admin screen: send messages and see everything that was sent. */
public final class MessagesPage extends ListPage<Message> {
    private static final List<RecipientRole> GROUPS =
            List.of(RecipientRole.DONOR, RecipientRole.VOLUNTEER, RecipientRole.BENEFICIARY);
    private final CommunicationController controller;

    public MessagesPage(CommunicationController controller) {
        super("Messages", "Send an email or SMS to one person or a whole group, or publish a social media post.",
                "No messages yet.", "From", "To", "Channel", "Subject", "Status", "Date");
        this.controller = controller;

        topButton("Social media post", "Publish a post that everyone can see", this::post);
        topButton("Message a group", "Send one message to all donors, volunteers or beneficiaries", this::broadcast);
        mainButton("+ New message", this::send);
        rowButton("Read", "Show the whole message", m -> true, m -> showText("Message", describe(m)));
        rowButton("Delete", "Remove the message from this list", m -> true, m -> {
            if (confirm("Delete this message?")) run("Message deleted.", () -> controller.deleteMessage(m.getMessageId()));
        });
    }

    @Override protected List<Message> items() { return controller.listMessages(); }
    @Override protected Object id(Message m) { return m.getMessageId(); }
    @Override protected Object[] row(Message m) {
        return new Object[]{m.getSenderName(), m.getRecipientName(), m.getChannel(), m.getSubject(), m.getStatus(), m.getSentAt()};
    }

    /** Also used by the inbox of the other users. */
    static String describe(Message m) {
        return "From    : " + m.getSenderName() + "\nTo      : " + m.getRecipientName() + " (" + m.getRecipientContact() + ")"
                + "\nChannel : " + m.getChannel() + "\nDate    : " + Theme.display(m.getSentAt())
                + "\nStatus  : " + Theme.display(m.getStatus()) + " - " + m.getProviderResponse()
                + "\nSubject : " + m.getSubject() + "\n\n" + m.getBody();
    }

    private void send() {
        List<RecipientContact> people = new ArrayList<>();
        for (RecipientRole group : GROUPS) people.addAll(controller.listRecipients(group));
        if (people.isEmpty()) throw new IllegalStateException("Add a donor, volunteer or beneficiary first.");
        FormDialog form = new FormDialog("New message").choice("To", people)
                .choice("Send by", List.of(ChannelType.EMAIL, ChannelType.SMS)).text("Subject", "").longText("Message");
        boolean saved = form.show(this, "Send", () -> {
            RecipientContact person = form.chosen("To");
            ChannelType channel = form.chosen("Send by");
            Message sent = controller.sendMessage("Administrator", person.getName(), person.getContactFor(channel),
                    person.getRole(), channel, form.get("Subject"), form.required("Message"),
                    person.getRole().accountKey(person.getId()));
            if (sent.getStatus() == MessageStatus.FAILED)
                throw new IllegalStateException("The message was not delivered: " + sent.getProviderResponse());
        });
        if (saved) showSuccess("Message sent.");
    }

    private void broadcast() {
        FormDialog form = new FormDialog("Message a group").choice("To all", GROUPS)
                .choice("Send by", List.of(ChannelType.EMAIL, ChannelType.SMS)).text("Subject", "").longText("Message");
        List<Message> sent = new ArrayList<>();
        boolean saved = form.show(this, "Send to group", () -> sent.addAll(controller.broadcastToRole("Administrator",
                form.chosen("To all"), form.chosen("Send by"), form.get("Subject"), form.required("Message"))));
        if (saved) {
            int total = controller.listRecipients(form.chosen("To all")).size();
            long delivered = sent.stream().filter(m -> m.getStatus() == MessageStatus.SENT).count();
            String summary = "Sent " + delivered + " of " + total + ". Failed " + (sent.size() - delivered)
                    + ". Missing contact " + (total - sent.size()) + ".";
            if (delivered == total) showSuccess(summary);
            else showError(summary);
        }
    }

    private void post() {
        FormDialog form = new FormDialog("Social media post").text("Account", "@ngo_official")
                .text("Title", "").longText("Post");
        if (form.show(this, "Publish", () -> controller.postOutreach("Administrator", form.required("Account"),
                form.get("Title"), form.required("Post"))))
            showSuccess("The post was published.");
    }
}
