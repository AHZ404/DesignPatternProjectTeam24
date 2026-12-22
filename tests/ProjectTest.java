import database.JsonRepository;
import donation.controller.DonationController;
import donation.service.DonationService;
import donation.model.*;
import donation.view.DonationPanel;
import beneficiary.controller.BeneficiaryController;
import beneficiary.service.BeneficiaryService;
import beneficiary.view.BeneficiaryPanel;
import beneficiary.model.AssistanceRequest.Status;
import volunteer.controller.VolunteerController;
import volunteer.view.VolunteerPanel;
import volunteer.model.*;
import volunteer.service.*;
import volunteer.command.*;
import user.model.EventCoordinator;
import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.*;
import java.time.*;
import java.util.List;
import java.util.function.Predicate;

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

    private static Component find(Component component, Predicate<Component> match) {
        if (match.test(component)) return component;
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                Component hit = find(child, match);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static JButton button(Component panel, String text) {
        return (JButton) find(panel, c -> c instanceof JButton b && text.equals(b.getText()));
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
        var v = new VolunteerService(new JsonVolunteerRepository(db), new VolunteerTaskFactory(), new ConsoleVolunteerNotifier());
        var admin = new EventCoordinator(0, "Administrator", "admin@ngo.org", "");
        var controller = new VolunteerController(v, admin);
        var panel = new VolunteerPanel(controller);
        panel.setDialogsEnabled(false);
        var inventory = new BeneficiaryPanel(new BeneficiaryController(b));
        db.registerObserver(inventory);
        db.registerObserver(new DonationPanel(dc));
        db.registerObserver(panel);

        int donor = donations.addDonor("Sam", "sam@example.org", "123", "T1").getDonorId();
        var card = dc.submitDonation(donor,"Credit Card",new String[]{"100.75","TEST"},true);
        check(card.getPaymentStrategy() instanceof FeeCoveredPayment, "Card wrapped");
        check(b.listResources().get(0).getStock() == 10075, "Financial inventory in cents");
        check(find(inventory, c -> c instanceof JTable t && t.getColumnCount() == 4
                && t.getRowCount() == 1 && t.getValueAt(0,3).equals(10075)) != null, "Observer refreshes inventory");
        blocked("Zero amount", () -> donations.recordDonation(donor,0,new CashPayment()));
        blocked("Non-finite amount", () -> donations.recordDonation(donor,Double.NaN,new CashPayment()));
        blocked("Invalid check", () -> new CheckPayment("", "Bank"));
        blocked("Invalid item quantity", () -> new InKindPayment("Rice","Food",-1));
        blocked("Donor history protected", () -> donations.deleteDonor(donor));
        var gift = dc.submitDonation(donor,"In-Kind Item",new String[]{"20","Rice","Food","10"},false);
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
        new DonationPanel(dc, donor);
        new BeneficiaryPanel(new BeneficiaryController(b),a);

        var volunteer = v.registerVolunteer("Sara","sara@example.org","123",List.of("Workshop"));
        int id = volunteer.getUserId();
        LocalDate today = LocalDate.now();
        v.addAvailability(id,today.getDayOfWeek(),LocalTime.of(8,0),LocalTime.of(17,0));
        controller.handleCreateTask(TaskType.WORKSHOP,"Tutoring",today.toString(),"09:00","14:00","Cairo","",1,null,"Math","");
        var task = v.getAllTasks().get(0);
        check(task instanceof WorkshopTask && task.getTypeDetails().contains("Math"),"Factory and task configuration");
        int assignment = v.assignTask(id,task.getTaskId(),"Teacher",admin).getAssignmentId();
        v.acceptAssignment(assignment);
        JTable tasks = (JTable) find(panel, c -> c instanceof JTable t && t.getColumnCount() == 11);
        tasks.setRowSelectionInterval(0,0);
        button(panel,"Start task").doClick();
        check(task.getStatus() == TaskStatus.IN_PROGRESS, "Start task through Swing");
        blocked("Prevent repeated start", () -> v.startTask(task.getTaskId(), admin));
        blocked("Finish requires resolved assignments", () -> v.finishTask(task.getTaskId(), admin));
        int first = v.recordHours(assignment,today,1).getRecordId();
        v.recordHours(assignment,today,2);
        int last = v.recordHours(assignment,today,1).getRecordId();
        blocked("Volunteer cannot approve", () -> new ApproveHoursCommand(v,first,volunteer).execute());
        JTable hours = (JTable) find(panel,c -> c instanceof JTable t && t.getColumnCount()==7 && t.getColumnName(5).equals("Approval"));
        hours.setRowSelectionInterval(0,1);
        button(panel,"Approve").doClick();
        check(volunteer.getApprovedHours() == 3 && controller.decisionHistory().size() == 2, "Bulk approval through Swing");
        button(panel,"Undo").doClick();
        check(volunteer.getApprovedHours() == 0, "Undo macro");
        button(panel,"Redo").doClick();
        check(volunteer.getApprovedHours() == 3, "Redo macro");
        hours.setRowSelectionInterval(2,2);
        button(panel,"Reject").doClick();
        check(v.getHourRecord(last).getApprovalStatus() == ApprovalStatus.REJECTED && volunteer.getApprovedHours()==3,"Swing rejection");
        controller.decideHours(List.of(first),true);
        check(controller.decisionHistory().size()==7 && volunteer.getApprovedHours()==3, "No duplicate credit or false history");
        v.completeAssignment(assignment,admin);
        button(panel,"Finish task").doClick();
        check(v.getTask(task.getTaskId()).getStatus() == TaskStatus.COMPLETED, "Finish task through Swing");
        blocked("Volunteer cannot issue certificate", () -> v.issueCertificate(id,CertificateType.PARTICIPATION,volunteer));
        v.issueCertificate(id,CertificateType.PARTICIPATION,admin);
        var personal = new VolunteerPanel(new VolunteerController(v,volunteer),id);
        check(button(personal,"Activate")==null && button(personal,"Approve")==null && button(personal,"Issue certificate")==null,
                "Personal view excludes admin actions");
        check(find(personal,c -> c instanceof JTextArea t && t.getText().contains("VC-"))!=null,"Personal certificate visible");
        blocked("Volunteer cannot reactivate", () -> v.activateVolunteer(id,volunteer));
    }
}
