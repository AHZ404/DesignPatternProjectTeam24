import beneficiary.controller.BeneficiaryController;
import beneficiary.model.AssistanceRequest.Status;
import beneficiary.service.BeneficiaryService;
import beneficiary.view.InventoryPage;
import beneficiary.view.RequestsPage;
import communication.model.ChannelType;
import communication.factory.CommunicationChannelFactory;
import communication.service.CommunicationService;
import database.DatabaseObserver;
import database.JsonRepository;
import donation.controller.DonationController;
import donation.decorator.FeeCoveredPayment;
import donation.service.DonationService;
import donation.strategy.*;
import user.model.EventCoordinator;
import volunteer.command.ApproveHoursCommand;
import volunteer.controller.VolunteerController;
import volunteer.factory.VolunteerTaskFactory;
import volunteer.model.*;
import volunteer.service.*;
import volunteer.state.AssignmentStatus;
import volunteer.template.*;
import volunteer.view.HoursPage;

import javax.swing.SwingUtilities;
import java.nio.file.*;
import java.time.*;
import java.util.List;

/** Runs against a temporary directory, including a real save and fresh JVM reload. */
public class ProjectTest {
    private static int passed;

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        System.out.println("PASS " + (++passed) + "  " + label);
    }

    private static void blocked(String label, Runnable attempt) {
        try { attempt.run(); }
        catch (IllegalArgumentException | IllegalStateException expected) {
            check(true, label);
            return;
        }
        throw new AssertionError(label);
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            Path temp = Files.createTempDirectory("team24-test-");
            try {
                for (String mode : List.of("write", "reload", "invalid")) {
                    if (mode.equals("invalid")) Files.writeString(temp.resolve("database.json"), "{bad");
                    Process child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                            "-Djava.awt.headless=true", "-Dteam24.data=" + temp, "-cp",
                            System.getProperty("java.class.path"), "ProjectTest", mode).inheritIO().start();
                    if (child.waitFor() != 0) throw new AssertionError(mode);
                }
                System.out.println("All checks passed.");
            } finally {
                Files.deleteIfExists(temp.resolve("database.json"));
                Files.deleteIfExists(temp);
            }
        } else if (args[0].equals("invalid")) {
            blocked("Corrupt file stops startup", JsonRepository::getInstance);
            check(Files.readString(Path.of(System.getProperty("team24.data"), "database.json")).equals("{bad"),
                    "Corrupt file unchanged");
        } else if (args[0].equals("reload")) {
            var db = JsonRepository.getInstance();
            check(db.read(d -> d.volunteers.values().iterator().next().getApprovedHours()) == 3, "Approved hours persisted");
            check(db.read(d -> d.volunteerCertificates.size()) == 1, "Certificate persisted");
            check(db.read(d -> d.volunteerAssignments.values().iterator().next().getStatus()) == AssignmentStatus.COMPLETED, "Assignment state persisted");
            check(db.read(d -> d.pendingDecisions.size()) == 1 && !db.read(d -> d.decisionLog.isEmpty()), "Command queue and log persisted");
            check(db.read(d -> d.volunteerHours.values().stream().filter(h -> h.getApprovalStatus() == ApprovalStatus.REJECTED).count()) == 1, "Rejection persisted");
            check(db.read(d -> d.resources.get(d.donations.get(1).getResourceId()).getStock()) == 10075, "Stock link persisted");
            check(new DonationService(db).generateReceipt(1).contains("3%"), "Decorator persisted");
            check(db.read(d -> d.requests.values().iterator().next().getStatus()) == Status.FULFILLED, "Request persisted");
        } else SwingUtilities.invokeAndWait(ProjectTest::workflows);
    }

    private static void workflows() {
        var db = JsonRepository.getInstance();
        var donations = new DonationService(db);
        var dc = new DonationController(donations);
        var b = new BeneficiaryService(db);
        var v = new VolunteerService(new VolunteerRepository(db), new VolunteerTaskFactory(), new CommunicationService(db));
        var admin = new EventCoordinator(0, "Administrator", "admin@ngo.org", "");
        var controller = new VolunteerController(v, admin);
        int[] refreshes = {0};
        DatabaseObserver counter = () -> refreshes[0]++;
        db.registerObserver(counter);
        db.registerObserver(new InventoryPage(new BeneficiaryController(b)));
        db.registerObserver(new RequestsPage(new BeneficiaryController(b), null));
        db.registerObserver(new HoursPage(controller, null));

        int donor = donations.addDonor("Sam", "sam@example.org", "123", "T1").getDonorId();
        var card = dc.submitDonation(donor, 100.75, DonationController.CREDIT_CARD, true, "TEST");
        check(card.getPaymentStrategy() instanceof FeeCoveredPayment, "Card wrapped");
        check(b.listResources().get(0).getStock() == 10075, "Financial inventory in cents");
        check(refreshes[0] == 2, "Observer: one notification for each saved change");
        blocked("Zero amount", () -> donations.recordDonation(donor,0,new CashPayment()));
        blocked("Non-finite amount", () -> donations.recordDonation(donor,Double.NaN,new CashPayment()));
        blocked("Invalid check", () -> new CheckPayment("", "Bank"));
        blocked("Invalid item quantity", () -> new InKindPayment("Rice","Food",-1));
        blocked("Donor history protected", () -> donations.deleteDonor(donor));
        var gift = dc.submitDonation(donor, 20, DonationController.IN_KIND, false, "Rice", "Food", "10");
        int rice = gift.getResourceId();
        var other = donations.recordDonation(donor, 5, new CashPayment());
        b.restock(other.getResourceId(), 30);
        donations.deleteDonation(other.getDonationId());
        check(db.read(d -> d.resources.get(other.getResourceId()).getStock()) == 30,"Reversal preserves restocks");
        int a = b.register("A","123","Cairo").getId();
        int z = b.register("B","456","Cairo").getId();
        int q = b.requestResource(a,rice,4,"Rice").getId();
        b.distribute(a,rice,2,q,"");
        check(b.listRequests().get(0).getStatus() == Status.IN_PROGRESS, "Partial fulfillment");
        blocked("Wrong recipient", () -> b.distribute(z,rice,2,q,""));
        blocked("Wrong resource", () -> b.distribute(a,card.getResourceId(),2,q,""));
        blocked("Negative quantity", () -> b.distribute(a,rice,-3,0,""));
        blocked("Excess quantity", () -> b.distribute(a,rice,3,q,""));
        blocked("Unknown request", () -> b.distribute(a,rice,1,999,""));
        blocked("Wrong request type", () -> b.recordService(a,"Education",q,""));
        check(db.read(d -> d.resources.get(rice).getStock()) == 8,"Failed actions leave stock unchanged");
        b.distribute(a,rice,2,q,"");
        blocked("Closed request", () -> b.cancelRequest(q));
        blocked("Referenced resource", () -> b.deleteResource(rice));
        blocked("Referenced beneficiary", () -> b.deleteBeneficiary(a));
        blocked("Distributed donation", () -> donations.deleteDonation(gift.getDonationId()));
        int service = b.requestService(z,"Training").getId();
        b.cancelRequest(service);
        blocked("Cancelled service", () -> b.recordService(z,"Training",service,""));
        int valid = b.requestService(a,"Education").getId();
        b.recordService(a,"Education",valid,"");
        b.recordImpact(a,"Completed course","");
        check(b.impactSummary(a).contains("Completed course"),"Service and impact report");
        for (ChannelType type : ChannelType.values())
            check(new CommunicationChannelFactory().createChannel(type) != null, "Factory creates the " + type + " adapter");

        var volunteer = v.registerVolunteer("Sara","sara@example.org","123",List.of("Workshop"));
        int id = volunteer.getUserId();
        LocalDate today = LocalDate.now();
        v.addAvailability(id,today.getDayOfWeek(),LocalTime.of(8,0),LocalTime.of(17,0));
        var task = controller.createWorkshop("Tutoring", today.atTime(9, 0), today.atTime(14, 0), "Math", List.of("Books"));
        controller.saveTask(task);
        check(task instanceof WorkshopTask && task.getTypeDetails().contains("Math"), "Factory creates a workshop");
        int assignment = v.assignTask(id, task.getTaskId(), "Teacher", admin).getAssignmentId();

        // State: what is allowed depends on the current state
        blocked("State: a pending assignment cannot be completed", () -> controller.complete(assignment));
        controller.accept(assignment);
        blocked("State: an accepted assignment cannot be accepted again", () -> controller.accept(assignment));

        // Template Method: the same steps, with different instructions for each task type
        String report = controller.startTask(task.getTaskId());
        check(report.contains("teach the topic: Math") && report.contains("Books"), "Template Method: workshop report with hook");
        check(!new OutreachTask("Visit", today.atTime(9, 0), today.atTime(10, 0)).startTask().contains("materials"),
                "Template Method: outreach report without hook");
        check(task.getStatus() == TaskStatus.IN_PROGRESS, "Task started");
        blocked("Prevent repeated start", () -> controller.startTask(task.getTaskId()));
        blocked("Finish requires resolved assignments", () -> controller.finishTask(task.getTaskId()));

        // Command: approve, reject, macro, undo, redo, log, queue and pinned records
        int first = v.recordHours(assignment, today, 1).getRecordId();
        int second = v.recordHours(assignment, today, 2).getRecordId();
        int last = v.recordHours(assignment, today, 1).getRecordId();
        blocked("Volunteer cannot approve", () -> new ApproveHoursCommand(v, first, volunteer).execute());
        blocked("Nothing to undo yet", controller::undo);
        int before = refreshes[0];
        controller.approveHours(List.of(first, second));
        check(controller.getVolunteer(id).getApprovedHours() == 3 && controller.decisionLog().size() == 2, "Macro approves two records");
        check(refreshes[0] == before + 1, "Macro is saved once");
        controller.undo();
        check(controller.getVolunteer(id).getApprovedHours() == 0, "Undo macro");
        controller.redo();
        check(controller.getVolunteer(id).getApprovedHours() == 3, "Redo macro");
        controller.rejectHours(List.of(last));
        check(v.getHourRecord(last).getApprovalStatus() == ApprovalStatus.REJECTED && controller.getVolunteer(id).getApprovedHours() == 3, "Reject");
        int logged = controller.decisionLog().size();
        blocked("Failed macro changes nothing", () -> controller.approveHours(List.of(last, first)));
        check(controller.decisionLog().size() == logged && controller.getVolunteer(id).getApprovedHours() == 3
                && v.getHourRecord(last).getApprovalStatus() == ApprovalStatus.REJECTED, "No false log entry or half-done macro");

        controller.undo(); // the last record is pending again
        controller.pinHours(List.of(last));
        controller.approvePinned();
        check(controller.getVolunteer(id).getApprovedHours() == 4 && controller.pinnedHours().equals(List.of(last)), "Approve pinned record");
        controller.undo();
        controller.queueHours(List.of(last), true);
        blocked("Same record cannot be queued twice", () -> controller.queueHours(List.of(last), false));
        controller.discardNextQueued();
        controller.queueHours(List.of(last), false);
        controller.runAllQueued();
        check(controller.queuedDecisions().isEmpty() && v.getHourRecord(last).getApprovalStatus() == ApprovalStatus.REJECTED,
                "Queued rejection runs");
        int waiting = v.recordHours(assignment, today, 1).getRecordId();
        controller.queueHours(List.of(waiting), true); // stays in the queue, checked after the reload

        controller.complete(assignment);
        controller.finishTask(task.getTaskId());
        check(v.getTask(task.getTaskId()).getStatus() == TaskStatus.COMPLETED, "Finish task");
        blocked("Volunteer cannot issue certificate", () -> v.issueCertificate(id, CertificateType.PARTICIPATION, volunteer));
        controller.issueCertificate(id, CertificateType.PARTICIPATION);
        blocked("Same certificate cannot be issued twice", () -> controller.issueCertificate(id, CertificateType.PARTICIPATION));
        check(controller.getCertificates(id).size() == 1, "Only one certificate exists");
        blocked("Volunteer cannot reactivate", () -> v.activateVolunteer(id, volunteer));
    }
}
