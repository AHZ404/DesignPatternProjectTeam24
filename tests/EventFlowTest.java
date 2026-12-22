import beneficiary.service.BeneficiaryService;
import communication.adapter.VolunteerNotifierAdapter;
import communication.controller.CommunicationController;
import communication.model.*;
import communication.service.CommunicationService;
import communication.view.CommunicationPanel;
import database.JsonRepository;
import donation.service.*;
import event.controller.EventController;
import event.model.Event;
import event.service.EventService;
import event.view.EventPanel;
import facade.AdminDashboardFacade;
import user.model.EventCoordinator;
import volunteer.model.*;
import volunteer.service.*;

import javax.swing.SwingUtilities;
import java.nio.file.*;
import java.time.*;
import java.util.List;

public class EventFlowTest {
    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        System.out.println("PASS " + label);
    }

    private static void blocked(Runnable action, String label) {
        try { action.run(); }
        catch (IllegalStateException | SecurityException | IllegalArgumentException expected) {
            check(true, label);
            return;
        }
        throw new AssertionError(label);
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            Path temp = Files.createTempDirectory("team24-events-");
            try {
                for (String mode : List.of("write", "reload")) {
                    Process test = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                            "-Djava.awt.headless=true", "-Dteam24.data=" + temp, "-cp",
                            System.getProperty("java.class.path"), "EventFlowTest", mode).inheritIO().start();
                    if (test.waitFor() != 0) throw new AssertionError(mode);
                }
            } finally {
                Files.deleteIfExists(temp.resolve("database.json"));
                Files.deleteIfExists(temp);
            }
        } else SwingUtilities.invokeAndWait(() -> run(args[0].equals("reload")));
    }

    private static void run(boolean reload) {
        var db = JsonRepository.getInstance();
        var messages = new CommunicationService(db);
        var admin = new EventService(db, messages, RecipientRole.ORGANIZATION, 0);
        var controller = new EventController(admin);
        db.registerObserver(new EventPanel(controller));
        var volunteers = new VolunteerService(new JsonVolunteerRepository(db),
                new VolunteerTaskFactory(), new VolunteerNotifierAdapter(messages));
        var donations = new DonationService(db);
        var beneficiaries = new BeneficiaryService(db);
        var summary = new AdminDashboardFacade(DonationProxy.forAdmin(donations), beneficiaries,
                volunteers, messages, admin);
        if (reload) {
            var first = admin.events().get(0);
            check(first.status() == Event.Status.COMPLETED, "Completed event persisted");
            check(admin.tickets(first.id()).get(0).attended(), "Check-in persisted");
            check(admin.events().get(1).status() == Event.Status.CANCELLED, "Cancellation persisted");
            check(messages.listMessages().stream().anyMatch(m -> "Event updated".equals(m.getSubject())
                    && m.getInboxKey() != null), "Notification ownership persisted");
            check(volunteers.getAllTasks().stream().allMatch(t -> t.getStatus() == TaskStatus.COMPLETED),
                    "All three task types persisted");
            blocked(() -> volunteers.getAllAssignments().get(0).accept(), "Restored assignment state rejects acceptance");
            return;
        }

        int donor = donations.addDonor("Sam", "sam@example.org", "", "").getDonorId();
        int other = donations.addDonor("Sam", "other@example.org", "", "").getDonorId();
        int beneficiary = beneficiaries.register("Aya", "01022222222", "Cairo").getId();
        var coordinator = new EventCoordinator(0, "Admin", "admin@example.org", "");
        var person = volunteers.registerVolunteer("Mona", "mona@example.org", "123", List.of());
        int volunteer = person.getUserId();
        var user = new EventService(db, messages, RecipientRole.DONOR, donor);
        db.registerObserver(new EventPanel(new EventController(user)));
        var communication = new CommunicationController(messages);
        db.registerObserver(new CommunicationPanel(communication));
        db.registerObserver(new CommunicationPanel(communication, RecipientRole.DONOR, "Sam", "sam@example.org", donor));

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        var event = admin.save(new Event(0, "Fundraiser", "Outreach", "Hall A", "",
                now.minusHours(1), now.plusHours(5), 2, Event.Status.SCHEDULED));
        int id = event.id();
        check(summary.getSummary().endsWith("sign-up: 1"), "Facade counts available events");
        blocked(() -> user.cancel(id), "Only admin can cancel");
        var ticket = user.registerSelf(id);
        blocked(() -> user.registerSelf(id), "Duplicate registration rejected");
        var second = admin.register(id, RecipientRole.BENEFICIARY, beneficiary);
        blocked(() -> user.withdraw(second.id()), "Cannot withdraw another ticket");
        blocked(() -> admin.register(id, RecipientRole.VOLUNTEER, volunteer), "Capacity enforced");
        check(user.tickets(id).size() == 1, "Own ticket only");
        check(admin.remind(id).equals("Sent: 2   Failed: 0"), "Email and SMS reminders");
        check(messages.listMessagesForUser(RecipientRole.DONOR, other, "other@example.org").isEmpty(),
                "Same name does not expose another inbox");
        admin.withdraw(second.id());
        check(admin.remaining(event) == 1, "Withdrawal frees one seat");
        blocked(() -> user.checkIn(ticket.id()), "Admin-only attendance");
        controller.checkIn(ticket);
        blocked(() -> controller.checkIn(ticket), "Reject reused ticket");
        controller.undoCheckIn(ticket);
        blocked(() -> controller.undoCheckIn(ticket), "Reject repeated undo");
        controller.checkIn(ticket);
        blocked(() -> user.withdraw(ticket.id()), "Cannot withdraw after check-in");

        var start = now.toLocalDate().atTime(10, 0);
        volunteers.addAvailability(volunteer, start.getDayOfWeek(), LocalTime.of(9, 0), LocalTime.of(15, 0));
        var task = volunteers.prepareTask(TaskType.WORKSHOP, "Setup", start, start.plusHours(1), coordinator);
        task.setEventId(id);
        volunteers.saveTask(task, coordinator);
        var assignment = volunteers.assignTask(volunteer, task.getTaskId(), "Host", coordinator);
        volunteers.acceptAssignment(assignment.getAssignmentId());
        blocked(() -> admin.complete(id), "Resolve linked tasks before completion");
        blocked(() -> admin.cancel(id), "Resolve linked tasks before cancellation");
        int before = messages.listMessages().size();
        var edited = admin.save(new Event(id, event.title(), event.type(), "Hall B", "New venue",
                event.start(), event.end(), 2, event.status()));
        check(messages.listMessages().size() == before + 2, "Edit reaches ticket holder and assigned volunteer");
        check(messages.listMessagesForUser(RecipientRole.VOLUNTEER, volunteer, person.getEmail()).get(0)
                .getBody().contains("Hall B"), "Volunteer sees updated venue");
        admin.save(edited);
        check(messages.listMessages().size() == before + 2, "Unchanged save sends nothing");
        admin.register(id, RecipientRole.VOLUNTEER, volunteer);
        admin.save(event);
        check(messages.listMessages().size() == before + 4, "Dual-role volunteer notified only once");
        blocked(() -> volunteers.startTask(task.getTaskId(), person), "Coordinator-only start");
        volunteers.startTask(task.getTaskId(), coordinator);
        volunteers.completeAssignment(assignment.getAssignmentId(), coordinator);
        volunteers.finishTask(task.getTaskId(), coordinator);
        for (TaskType type : List.of(TaskType.FUNDRAISER, TaskType.OUTREACH)) {
            var extra = volunteers.prepareTask(type, type.name(), start, start.plusHours(1), coordinator);
            volunteers.saveTask(extra, coordinator);
            volunteers.startTask(extra.getTaskId(), coordinator);
            check(extra.getStatus() == TaskStatus.IN_PROGRESS, "Start " + type);
            volunteers.finishTask(extra.getTaskId(), coordinator);
        }
        admin.complete(id);
        blocked(() -> admin.undoCheckIn(ticket.id()), "Completion locks attendance");
        var next = admin.save(new Event(0, "Seminar", "Training", "Hall C", "",
                now.plusDays(1), now.plusDays(2), 3, Event.Status.SCHEDULED));
        user.registerSelf(next.id());
        check(admin.cancel(next.id()).contains("Sent: 1"), "Cancellation reaches attendee");
        check(summary.getSummary().endsWith("sign-up: 0"), "Facade excludes closed events");
        check(messages.postOutreach("Admin", "@ngo", "News", "Welcome").getStatus() == MessageStatus.SENT,
                "Simulated social outreach");
    }
}
