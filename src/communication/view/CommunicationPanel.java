package communication.view;

import communication.controller.CommunicationController;
import communication.model.*;
import database.DatabaseObserver;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Objects;

/** MVC View for Communication Management matching DonationPanel and BeneficiaryPanel design. */
public final class CommunicationPanel extends JPanel implements DatabaseObserver {
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final CommunicationController controller;
    private final RecipientRole currentUserRole; // null = Admin view
    private final String currentUserName;
    private final String currentUserContact;
    private final int currentUserId;

    private final JTable logTable = new JTable();
    private final JComboBox<Object> filterRole = new JComboBox<>(new Object[]{"All Roles",
            RecipientRole.DONOR, RecipientRole.VOLUNTEER, RecipientRole.BENEFICIARY,
            RecipientRole.ORGANIZATION, RecipientRole.PUBLIC});
    private final JComboBox<Object> filterChannel = new JComboBox<>(new Object[]{"All Channels",
            ChannelType.EMAIL, ChannelType.SMS, ChannelType.SOCIAL_MEDIA});
    private final JTextField searchField = new JTextField(16);

    // Send Message tab controls (Admin)
    private final JComboBox<RecipientRole> roleCombo = new JComboBox<>(new RecipientRole[]{
            RecipientRole.DONOR, RecipientRole.VOLUNTEER, RecipientRole.BENEFICIARY,
            RecipientRole.ORGANIZATION, RecipientRole.PUBLIC});
    private final JComboBox<RecipientContact> recipientCombo = new JComboBox<>();
    private final JComboBox<ChannelType> channelCombo = new JComboBox<>(ChannelType.values());
    private final JTextField customContactField = new JTextField(22);
    private final JTextField subjectField = new JTextField(28);
    private final JTextArea bodyArea = new JTextArea(6, 40);

    private List<Message> displayedMessages = List.of();

    /** Admin constructor: full send, broadcast, social outreach, and message log tabs. */
    public CommunicationPanel(CommunicationController controller) {
        this(controller, null, "Administrator", "admin@ngo.org", 0);
    }

    /** User constructor: view own/public messages and send inquiries to the organization. */
    public CommunicationPanel(CommunicationController controller,
                              RecipientRole currentUserRole,
                              String currentUserName,
                              String currentUserContact, int currentUserId) {
        super(new BorderLayout(8, 8));
        this.controller = Objects.requireNonNull(controller);
        this.currentUserRole = currentUserRole;
        this.currentUserName = currentUserName;
        this.currentUserContact = currentUserContact;
        this.currentUserId = currentUserId;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel(currentUserRole == null
                ? "Communication Module  |  Adapter Pattern (Email, SMS & Social Media)"
                : "My Messages  |  Updates, Announcements & Contact Organization");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        add(title, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        if (currentUserRole == null) {
            tabs.addTab("Send Message", sendMessageTab());
            tabs.addTab("Broadcast & Social Outreach", broadcastTab());
            tabs.addTab("Message Log", messageLogTab());
        } else {
            tabs.addTab("Inbox & Public Updates", messageLogTab());
            tabs.addTab("Contact Organization", contactOrgTab());
        }
        add(tabs, BorderLayout.CENTER);

        refreshRecipients();
        refresh();
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private static void setup(JTable table, DefaultTableModel model) {
        table.setModel(model);
        table.setRowHeight(25);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
    }

    private JPanel sendMessageTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        g.gridx = 0; g.gridy = row; g.weightx = 0;
        form.add(new JLabel("Recipient Role:"), g);
        g.gridx = 1; g.weightx = 1;
        form.add(roleCombo, g);

        row++;
        g.gridx = 0; g.gridy = row; g.weightx = 0;
        form.add(new JLabel("Select Recipient:"), g);
        g.gridx = 1; g.weightx = 1;
        form.add(recipientCombo, g);

        row++;
        g.gridx = 0; g.gridy = row; g.weightx = 0;
        form.add(new JLabel("Channel (Adapter):"), g);
        g.gridx = 1; g.weightx = 1;
        form.add(channelCombo, g);

        row++;
        g.gridx = 0; g.gridy = row; g.weightx = 0;
        form.add(new JLabel("Contact / Handle:"), g);
        g.gridx = 1; g.weightx = 1;
        form.add(customContactField, g);

        row++;
        g.gridx = 0; g.gridy = row; g.weightx = 0;
        form.add(new JLabel("Subject / Title:"), g);
        g.gridx = 1; g.weightx = 1;
        form.add(subjectField, g);

        row++;
        g.gridx = 0; g.gridy = row; g.weightx = 0; g.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Message Body:"), g);
        g.gridx = 1; g.weightx = 1; g.weighty = 1; g.fill = GridBagConstraints.BOTH;
        bodyArea.setLineWrap(true);
        bodyArea.setWrapStyleWord(true);
        form.add(new JScrollPane(bodyArea), g);

        roleCombo.addActionListener(e -> refreshRecipients());
        recipientCombo.addActionListener(e -> fillContactFromSelection());
        channelCombo.addActionListener(e -> fillContactFromSelection());

        JButton sendBtn = new JButton("Send Message");
        sendBtn.addActionListener(e -> onSendMessage());
        JButton clearBtn = new JButton("Clear");
        clearBtn.addActionListener(e -> {
            subjectField.setText("");
            bodyArea.setText("");
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        actions.add(sendBtn);
        actions.add(clearBtn);

        root.add(form, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private JPanel broadcastTab() {
        JPanel root = new JPanel(new GridLayout(1, 2, 12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Left: Role broadcast
        JPanel bPanel = new JPanel(new BorderLayout(8, 8));
        bPanel.setBorder(BorderFactory.createTitledBorder("Broadcast to Group"));
        JComboBox<RecipientRole> bRole = new JComboBox<>(new RecipientRole[]{
                RecipientRole.DONOR, RecipientRole.VOLUNTEER, RecipientRole.BENEFICIARY});
        JComboBox<ChannelType> bChannel = new JComboBox<>(new ChannelType[]{
                ChannelType.EMAIL, ChannelType.SMS});
        JTextField bSubject = new JTextField(20);
        JTextArea bBody = new JTextArea(6, 25);
        bBody.setLineWrap(true);
        bBody.setWrapStyleWord(true);

        JPanel bForm = new JPanel(new GridLayout(0, 2, 6, 6));
        bForm.add(new JLabel("Target Group:")); bForm.add(bRole);
        bForm.add(new JLabel("Channel:")); bForm.add(bChannel);
        bForm.add(new JLabel("Subject:")); bForm.add(bSubject);

        JButton bSend = new JButton("Send Broadcast");
        bSend.addActionListener(e -> {
            try {
                List<Message> sent = controller.broadcastToRole(
                        currentUserName,
                        (RecipientRole) bRole.getSelectedItem(),
                        (ChannelType) bChannel.getSelectedItem(),
                        bSubject.getText(),
                        bBody.getText()
                );
                long ok = sent.stream().filter(m -> m.getStatus() == MessageStatus.SENT).count();
                JOptionPane.showMessageDialog(this,
                        "Broadcast completed: " + ok + "/" + sent.size() + " sent.",
                        "Broadcast", JOptionPane.INFORMATION_MESSAGE);
                bSubject.setText("");
                bBody.setText("");
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Broadcast Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        bPanel.add(bForm, BorderLayout.NORTH);
        bPanel.add(new JScrollPane(bBody), BorderLayout.CENTER);
        bPanel.add(bSend, BorderLayout.SOUTH);

        // Right: Social media outreach
        JPanel sPanel = new JPanel(new BorderLayout(8, 8));
        sPanel.setBorder(BorderFactory.createTitledBorder("Social Media Outreach Post"));
        JTextField sHandle = new JTextField("@ngo_official", 20);
        JTextField sTitle = new JTextField(20);
        JTextArea sBody = new JTextArea(6, 25);
        sBody.setLineWrap(true);
        sBody.setWrapStyleWord(true);

        JPanel sForm = new JPanel(new GridLayout(0, 2, 6, 6));
        sForm.add(new JLabel("Account Handle:")); sForm.add(sHandle);
        sForm.add(new JLabel("Campaign Title:")); sForm.add(sTitle);

        JButton sPost = new JButton("Publish Outreach Post");
        sPost.addActionListener(e -> {
            try {
                Message m = controller.postOutreach(currentUserName, sHandle.getText(), sTitle.getText(), sBody.getText());
                JOptionPane.showMessageDialog(this,
                        "Status: " + m.getStatus() + "\n" + m.getProviderResponse(),
                        "Social Media Outreach", JOptionPane.INFORMATION_MESSAGE);
                sTitle.setText("");
                sBody.setText("");
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Outreach Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        sPanel.add(sForm, BorderLayout.NORTH);
        sPanel.add(new JScrollPane(sBody), BorderLayout.CENTER);
        sPanel.add(sPost, BorderLayout.SOUTH);

        root.add(bPanel);
        root.add(sPanel);
        return root;
    }

    private JPanel messageLogTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        if (currentUserRole == null) {
            JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
            filters.add(new JLabel("Role:")); filters.add(filterRole);
            filters.add(new JLabel("Channel:")); filters.add(filterChannel);
            filters.add(new JLabel("Search:")); filters.add(searchField);
            JButton applyBtn = new JButton("Apply");
            applyBtn.addActionListener(e -> refresh());
            filters.add(applyBtn);
            root.add(filters, BorderLayout.NORTH);
        }

        root.add(new JScrollPane(logTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 5));
        JButton viewBtn = new JButton("View Message Details");
        viewBtn.addActionListener(e -> onViewDetails());
        actions.add(viewBtn);

        if (currentUserRole == null) {
            JButton deleteBtn = new JButton("Delete Selected");
            deleteBtn.addActionListener(e -> onDeleteSelected());
            actions.add(deleteBtn);
        }
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());
        actions.add(refreshBtn);

        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private JPanel contactOrgTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JComboBox<ChannelType> chBox = new JComboBox<>(new ChannelType[]{ChannelType.EMAIL, ChannelType.SMS});
        JTextField subj = new JTextField(26);
        JTextArea body = new JTextArea(6, 36);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Send Via:")); form.add(chBox);
        form.add(new JLabel("Subject:")); form.add(subj);

        JButton send = new JButton("Send to Organization Admin");
        send.addActionListener(e -> {
            try {
                ChannelType ch = (ChannelType) chBox.getSelectedItem();
                String target = ch == ChannelType.SMS ? "+1-555-0100" : "admin@ngo.org";
                Message m = controller.sendMessage(
                        currentUserName, "Organization Admin", target,
                        RecipientRole.ORGANIZATION, ch, subj.getText(), body.getText(), currentUserRole.accountKey(currentUserId));
                JOptionPane.showMessageDialog(this,
                        "Message " + m.getStatus() + "!\n" + m.getProviderResponse(),
                        "Sent", JOptionPane.INFORMATION_MESSAGE);
                subj.setText("");
                body.setText("");
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        root.add(form, BorderLayout.NORTH);
        root.add(new JScrollPane(body), BorderLayout.CENTER);
        root.add(send, BorderLayout.SOUTH);
        return root;
    }

    private void refreshRecipients() {
        RecipientRole role = (RecipientRole) roleCombo.getSelectedItem();
        recipientCombo.removeAllItems();
        if (role == null) return;
        for (RecipientContact rc : controller.listRecipients(role)) {
            recipientCombo.addItem(rc);
        }
        fillContactFromSelection();
    }

    private void fillContactFromSelection() {
        RecipientContact selected = (RecipientContact) recipientCombo.getSelectedItem();
        ChannelType channel = (ChannelType) channelCombo.getSelectedItem();
        if (selected != null && channel != null) {
            customContactField.setText(selected.getContactFor(channel));
        }
    }

    private void onSendMessage() {
        try {
            RecipientRole role = (RecipientRole) roleCombo.getSelectedItem();
            RecipientContact selected = (RecipientContact) recipientCombo.getSelectedItem();
            ChannelType channel = (ChannelType) channelCombo.getSelectedItem();
            String recipientName = selected != null ? selected.getName() : customContactField.getText();
            Message m = controller.sendMessage(
                    currentUserName,
                    recipientName,
                    customContactField.getText(),
                    role,
                    channel,
                    subjectField.getText(),
                    bodyArea.getText(),
                    selected != null && selected.getContactFor(channel).equalsIgnoreCase(customContactField.getText().trim())
                            ? role.accountKey(selected.getId()) : null
            );
            int type = m.getStatus() == MessageStatus.SENT
                    ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE;
            JOptionPane.showMessageDialog(this,
                    "Status: " + m.getStatus() + "\n" + m.getProviderResponse(),
                    "Message Dispatch Result", type);
            subjectField.setText("");
            bodyArea.setText("");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Send Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Message getSelectedMessage() {
        int viewRow = logTable.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = logTable.convertRowIndexToModel(viewRow);
        return (modelRow >= 0 && modelRow < displayedMessages.size()) ? displayedMessages.get(modelRow) : null;
    }

    private void onViewDetails() {
        Message m = getSelectedMessage();
        if (m == null) {
            JOptionPane.showMessageDialog(this, "Select a message row first.", "Message Details", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String details = "ID: " + m.getMessageId()
                + "\nDate: " + (m.getSentAt() != null ? DATE_FMT.format(m.getSentAt()) : "")
                + "\nFrom: " + m.getSenderName()
                + "\nTo: " + m.getRecipientName() + " (" + m.getRecipientRole() + ")"
                + "\nContact/Handle: " + m.getRecipientContact()
                + "\nChannel: " + m.getChannel()
                + "\nStatus: " + m.getStatus()
                + "\nProvider Response: " + m.getProviderResponse()
                + "\nSubject: " + m.getSubject()
                + "\n\n" + m.getBody();
        JTextArea area = new JTextArea(details, 14, 48);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "Message #" + m.getMessageId(), JOptionPane.PLAIN_MESSAGE);
    }

    private void onDeleteSelected() {
        Message m = getSelectedMessage();
        if (m == null) {
            JOptionPane.showMessageDialog(this, "Select a message row first.", "Delete Message", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete message #" + m.getMessageId() + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            controller.deleteMessage(m.getMessageId());
        }
    }

    public void refresh() {
        if (currentUserRole == null) {
            RecipientRole rf = filterRole.getSelectedItem() instanceof RecipientRole
                    ? (RecipientRole) filterRole.getSelectedItem() : null;
            ChannelType cf = filterChannel.getSelectedItem() instanceof ChannelType
                    ? (ChannelType) filterChannel.getSelectedItem() : null;
            displayedMessages = controller.listMessagesFiltered(rf, cf, searchField.getText());
        } else {
            displayedMessages = controller.listMessagesForUser(currentUserRole, currentUserId, currentUserContact);
        }

        DefaultTableModel tm = model("ID", "Date", "From", "To", "Role", "Channel", "Subject", "Status");
        for (Message m : displayedMessages) {
            tm.addRow(new Object[]{
                    m.getMessageId(),
                    m.getSentAt() != null ? DATE_FMT.format(m.getSentAt()) : "",
                    m.getSenderName(),
                    m.getRecipientName(),
                    m.getRecipientRole(),
                    m.getChannel(),
                    m.getSubject(),
                    m.getStatus()
            });
        }
        setup(logTable, tm);
    }

    @Override
    public void databaseChanged() {
        SwingUtilities.invokeLater(() -> {
            if (currentUserRole == null) {
                RecipientContact previous = (RecipientContact) recipientCombo.getSelectedItem();
                refreshRecipients();
                if (previous != null) {
                    for (int i = 0; i < recipientCombo.getItemCount(); i++) {
                        if (recipientCombo.getItemAt(i).getId() == previous.getId()) {
                            recipientCombo.setSelectedIndex(i);
                            break;
                        }
                    }
                }
            }
            refresh();
        });
    }
}
