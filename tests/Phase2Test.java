import beneficiary.controller.BeneficiaryController;
import beneficiary.service.BeneficiaryService;
import donation.controller.DonationController;
import donation.proxy.DonationProxy;
import event.controller.EventController;
import event.service.EventService;
import user.model.EventCoordinator;
import volunteer.model.ApprovalStatus;
import volunteer.command.CommandInvoker;
import volunteer.command.CommandLog;
import volunteer.command.CommandQueue;
import communication.model.*;
import communication.service.CommunicationService;
import database.JsonRepository;
import donation.service.DonationService;
import ui.Page;
import volunteer.controller.VolunteerController;
import volunteer.factory.VolunteerTaskFactory;
import volunteer.model.SkillLevel;
import volunteer.service.*;
import volunteer.view.*;

import javax.swing.*;
import java.awt.Container;
import java.nio.file.Files;
import java.time.*;
import java.util.List;

/** Regression cases for volunteer decisions, access checks, reports and Swing tables. Uses a fresh temporary database. */
public class Phase2Test {
    private static void check(boolean ok, String test) {
        if (!ok) throw new AssertionError(test);
        System.out.println("PASS " + test);
    }

    public static void main(String[] args) throws Exception {
        var temp = Files.createTempDirectory("team24-review-");
        System.setProperty("team24.data", temp.toString());
        try {
            SwingUtilities.invokeAndWait(Phase2Test::run);
        } finally {
            Files.deleteIfExists(temp.resolve("database.json"));
            Files.deleteIfExists(temp);
        }
    }

    private static void blocked(String label, Runnable operation) {
        try {
            operation.run();
            throw new AssertionError(label);
        } catch (IllegalStateException | IllegalArgumentException | SecurityException expected) {
            check(true, label);
        }
    }

    private static void run() {
        var db = JsonRepository.getInstance();
        var log = new CommandLog(db);
        var invoker = new CommandInvoker(log, new CommandQueue(db, log));
        invoker.pressOn(CommandInvoker.SELECTED);
        invoker.pressOff(CommandInvoker.SELECTED);
        invoker.pressOn(CommandInvoker.PINNED);
        invoker.pressOff(CommandInvoker.PINNED);
        check(log.entries().isEmpty(), "NoCommand leaves the decision log empty");
        blocked("NoCommand leaves undo empty", invoker::undo);

        var service = new CommunicationService(db);
        var donors = new DonationService(db);
        var donor = donors.addDonor("Alex", "alex@example.org", "", "A");
        donors.addDonor("Sam", "sam@example.org", "01012345678", "B");
        var role = RecipientRole.DONOR;
        String key = role.accountKey(donor.getDonorId());
        var sms = service.broadcastToRole("Admin", role, ChannelType.SMS, "News", "Hello");
        check(sms.size() == 1 && sms.get(0).getRecipientContact().equals("01012345678"),
                "Group SMS skips a missing phone");
        var direct = service.sendMessage("Admin", "Alex", donor.getEmail(), role,
                ChannelType.EMAIL, "News", "Hello", key);
        var failed = service.sendMessage("Admin", "Alex", donor.getEmail(), role,
                ChannelType.SMS, "News", "Hello", key);
        var post = service.postOutreach("Admin", "@team", "Welcome", "Join us");
        check(failed.getStatus() == MessageStatus.FAILED, "SMS rejects an email address");
        check(service.listMessages().equals(List.of(post, failed, direct, sms.get(0))),
                "Admin history includes failures in reverse insertion order");
        check(service.listMessagesForUser(role, donor.getDonorId(), donor.getEmail()).equals(List.of(post, direct)),
                "Inbox includes own and public messages, excludes failed and unrelated ones");

        var today = LocalDate.now();
        var dc = new DonationController(DonationProxy.forAdmin(donors));
        dc.submitDonation(donor.getDonorId(), 75.25, DonationController.CASH, false);
        check(dc.donationSummary(today, today).contains("75.25"), "Donation totals include both endpoints");
        check(!dc.donationSummary(today.minusDays(5), today.minusDays(1)).contains("75.25"), "Date range excludes donation");
        var events = new EventController(new EventService(db, service, RecipientRole.ORGANIZATION, 0));
        var now = LocalDateTime.now();
        var event = events.save(0, "Meet", "Workshop", "Hall", "", now.minusMinutes(10), now.plusHours(2), 5);
        var ticket = events.register(event, service.listRecipients(role).get(0));
        events.checkIn(ticket);
        check(events.attendanceReport(event).contains("Checked in 1 of 1"), "Attendance report");
        var guest = new EventController(new EventService(db, service, role, donor.getDonorId()));
        blocked("Attendance restricted to admin", () -> guest.attendanceReport(event));

        var aid = new BeneficiaryService(db);
        int first = aid.register("Student A", "01000000001", "").getId();
        int second = aid.register("Student B", "01000000002", "").getId();
        var own = new BeneficiaryController(aid, first);
        int foreign = aid.requestService(second, "Training").getId();
        own.requestService(first, "Tuition");
        check(own.listRequests().size() == 1, "Own requests only");
        blocked("Other request protected", () -> own.cancelRequest(foreign));
        blocked("Inventory changes restricted", () -> own.addResource("Item", "Type", 1));

        var volunteers = new VolunteerService(new VolunteerRepository(db), new VolunteerTaskFactory(), service);
        var person = volunteers.registerVolunteer("Alex", "v@example.org", "", List.of());
        var controller = new VolunteerController(volunteers, person);
        int id = person.getUserId();
        volunteers.addSkill(id, "Math", SkillLevel.EXPERT, true);
        volunteers.addAvailability(id, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
        removeOnlyRow(db, new SkillsPage(controller, id));
        removeOnlyRow(db, new AvailabilityPage(controller, id));
        var other = volunteers.registerVolunteer("Sam", "s@example.org", "", List.of());
        var stranger = new VolunteerController(volunteers, other);
        var admin = new VolunteerController(volunteers, new EventCoordinator(0, "Admin", "a@example.org", ""));
        volunteers.addAvailability(id, today.getDayOfWeek(), LocalTime.MIN, LocalTime.of(23, 59));
        var task = admin.createWorkshop("Tutoring", today.atTime(9, 0), today.atTime(11, 0), "Math", List.of());
        admin.saveTask(task);
        admin.assign(id, task.getTaskId(), "Tutor");
        int assignment = controller.getAssignments().get(0).getAssignmentId();
        blocked("Another volunteer cannot accept", () -> stranger.accept(assignment));
        blocked("Another volunteer cannot decline", () -> stranger.decline(assignment));
        controller.accept(assignment);
        blocked("Start required before completion", () -> admin.complete(assignment));
        blocked("Start required before logging hours", () -> controller.logHours(assignment, today, 1));
        admin.startTask(task.getTaskId());
        blocked("Another volunteer cannot log time", () -> stranger.logHours(assignment, today, 1));
        blocked("Wrong date rejected", () -> controller.logHours(assignment, today.minusDays(1), 1));
        controller.logHours(assignment, today, 1);
        check(stranger.getAssignments().isEmpty() && stranger.getHourRecords().isEmpty(), "Private assignment and hour lists");
        blocked("Total limited to task duration", () -> controller.logHours(assignment, today, 2));
        int record = controller.getHourRecords().get(0).getRecordId();
        var ids = List.of(record);
        blocked("Only admin can queue decisions", () -> controller.queueHours(ids, true));
        admin.pinHours(ids);
        admin.rejectPinned();
        check(volunteers.getHourRecord(record).getApprovalStatus() == ApprovalStatus.REJECTED, "Pinned off rejects");
        admin.undo();
        admin.approvePinned();
        check(volunteers.getHourRecord(record).getApprovalStatus() == ApprovalStatus.APPROVED, "Pinned on approves");
        admin.undo();
        admin.queueHours(ids, true);
        blocked("Queued record protected from approval", () -> admin.approveHours(ids));
        blocked("Queued record protected from pinned rejection", admin::rejectPinned);
        admin.runNextQueued();
        check(admin.queuedDecisions().isEmpty() && volunteers.getHourRecord(record).getApprovalStatus() == ApprovalStatus.APPROVED,
                "One queued decision executed exactly once");
        admin.undo();
        admin.queueHours(ids, false);
        blocked("Redo cannot bypass the queue", admin::redo);
        admin.runAllQueued();
        controller.logHours(assignment, today, 2);
        blocked("Undo cannot restore excess hours", admin::undo);
        admin.complete(assignment);
        admin.finishTask(task.getTaskId());

        // A second assignment on the same day must still respect the volunteer's daily limit.
        var more = admin.createWorkshop("Support", today.atStartOfDay(), today.atTime(23, 0), "Help", List.of());
        admin.saveTask(more);
        admin.assign(id, more.getTaskId(), "Helper");
        int otherId = admin.getAssignments().get(1).getAssignmentId();
        controller.accept(otherId);
        admin.startTask(more.getTaskId());
        blocked("Daily cap across assignments", () -> controller.logHours(otherId, today, 23));
    }

    private static void removeOnlyRow(JsonRepository db, Page page) {
        page.refresh();
        db.registerObserver(page);
        var table = find(page, JTable.class);
        table.setRowSelectionInterval(0, 0);
        find(page, JButton.class).doClick();
        page.refresh();
        check(table.getRowCount() == 0, "Last row removed from " + page.getTitle());
        db.removeObserver(page);
    }

    private static <T> T find(Container root, Class<T> type) {
        if (type.isInstance(root) && (!(root instanceof JButton button) || "Remove".equals(button.getText())))
            return type.cast(root);
        for (var child : root.getComponents()) {
            if (child instanceof Container container) {
                T found = find(container, type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
