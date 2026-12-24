package volunteer.controller;

import database.JsonRepository;
import event.model.Event;
import user.model.EventCoordinator;
import user.model.User;
import volunteer.command.ApproveHoursCommand;
import volunteer.command.Command;
import volunteer.command.CommandInvoker;
import volunteer.command.CommandLog;
import volunteer.command.CommandQueue;
import volunteer.command.DecisionRequest;
import volunteer.command.MacroCommand;
import volunteer.command.RejectHoursCommand;
import volunteer.model.ApprovalStatus;
import volunteer.model.AvailabilitySlot;
import volunteer.model.CertificateType;
import volunteer.model.Skill;
import volunteer.model.SkillLevel;
import volunteer.model.Volunteer;
import volunteer.model.VolunteerCertificate;
import volunteer.model.VolunteerHourRecord;
import volunteer.service.VolunteerService;
import volunteer.state.VolunteerAssignment;
import volunteer.template.FundraiserTask;
import volunteer.template.OutreachTask;
import volunteer.template.TaskType;
import volunteer.template.VolunteerTask;
import volunteer.template.WorkshopTask;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** MVC Controller for the volunteer screens. It is also the Client of the Command pattern: it creates the commands. */
public class VolunteerController {
    private final VolunteerService service;
    private final User currentUser;
    private final CommandLog log = new CommandLog(JsonRepository.getInstance());
    private final CommandQueue queue = new CommandQueue(JsonRepository.getInstance(), log);
    private final CommandInvoker invoker = new CommandInvoker(log, queue);
    private List<Integer> pinned = List.of();

    public VolunteerController(VolunteerService service, User currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    private boolean admin() { return currentUser instanceof EventCoordinator; }

    private void requireAdmin() {
        if (!admin()) throw new SecurityException("Administrator access required.");
    }

    private void requireOwner(int volunteerId) {
        if (!admin() && currentUser.getUserId() != volunteerId)
            throw new SecurityException("Select your own volunteer account.");
    }

    private void requireAssignmentAccess(int id) {
        requireOwner(service.getAssignment(id).getVolunteerId());
    }

    // ---- Command pattern: hour decisions ----

    /** One record gives a single command. Several records give a macro command. */
    private Command createCommand(List<Integer> recordIds, boolean approve) {
        requireAdmin();
        if (recordIds.isEmpty()) throw new IllegalArgumentException("Select one or more hour records first.");
        List<Command> commands = new ArrayList<>();
        for (int id : recordIds) {
            commands.add(approve ? new ApproveHoursCommand(service, id, currentUser)
                                 : new RejectHoursCommand(service, id, currentUser));
        }
        return commands.size() == 1 ? commands.get(0) : new MacroCommand(commands);
    }

    private void loadSlot(int slot, List<Integer> recordIds) {
        invoker.setCommand(slot, createCommand(recordIds, true), createCommand(recordIds, false));
    }

    public void approveHours(List<Integer> recordIds) {
        loadSlot(CommandInvoker.SELECTED, recordIds);
        invoker.pressOn(CommandInvoker.SELECTED);
    }

    public void rejectHours(List<Integer> recordIds) {
        loadSlot(CommandInvoker.SELECTED, recordIds);
        invoker.pressOff(CommandInvoker.SELECTED);
    }

    public void undo() { requireAdmin(); invoker.undo(); }
    public void redo() { requireAdmin(); invoker.redo(); }
    public List<String> decisionLog() { requireAdmin(); return log.entries(); }

    public void pinHours(List<Integer> recordIds) {
        requireAdmin();
        loadSlot(CommandInvoker.PINNED, recordIds);
        pinned = List.copyOf(recordIds);
    }

    public List<Integer> pinnedHours() { return pinned; }
    public void approvePinned() { requireAdmin(); invoker.pressOn(CommandInvoker.PINNED); }
    public void rejectPinned() { requireAdmin(); invoker.pressOff(CommandInvoker.PINNED); }

    public void queueHours(List<Integer> recordIds, boolean approve) {
        requireAdmin();
        if (recordIds.isEmpty() || recordIds.stream().distinct().count() != recordIds.size())
            throw new IllegalArgumentException("Select one or more distinct records.");
        for (int id : recordIds) {
            if (service.getHourRecord(id).getApprovalStatus() != ApprovalStatus.PENDING)
                throw new IllegalStateException("Only pending records can be queued.");
        }
        queue.add(new DecisionRequest(currentUser.getUserId(), approve, recordIds));
    }

    public List<DecisionRequest> queuedDecisions() { requireAdmin(); return queue.waiting(); }

    public void runNextQueued() {
        requireAdmin();
        List<DecisionRequest> waiting = queue.waiting();
        if (waiting.isEmpty()) throw new IllegalStateException("The queue is empty.");
        DecisionRequest next = waiting.get(0);
        if (next.actorId != currentUser.getUserId())
            throw new IllegalStateException("This request was queued by a different coordinator.");
        invoker.runQueued(createCommand(next.ids, next.approve));
    }

    public void runAllQueued() {
        do runNextQueued(); while (!queue.waiting().isEmpty());
    }

    public void discardNextQueued() { requireAdmin(); queue.discardFirst(); }

    // ---- Volunteers ----

    public Volunteer register(String name, String email, String phone, List<String> preferences) {
        requireAdmin();
        return service.registerVolunteer(name, email, phone, preferences);
    }

    public void updateProfile(int id, String name, String email, String phone, List<String> preferences) {
        requireOwner(id);
        service.updateVolunteer(id, name, email, phone, preferences);
    }

    public void activate(int id) { service.activateVolunteer(id, currentUser); }
    public void deactivate(int id) { requireAdmin(); service.deactivateVolunteer(id); }
    public List<Volunteer> getVolunteers() {
        return admin() ? service.getAllVolunteers() : List.of(getVolunteer(currentUser.getUserId()));
    }
    public Volunteer getVolunteer(int id) { requireOwner(id); return service.getVolunteer(id); }

    public void addSkill(int volunteerId, String name, SkillLevel level, boolean certified) {
        requireOwner(volunteerId);
        service.addSkill(volunteerId, name, level, certified);
    }

    public void removeSkill(int volunteerId, Skill skill) { requireOwner(volunteerId); service.removeSkill(volunteerId, skill.getSkillId()); }

    public void addAvailability(int volunteerId, DayOfWeek day, LocalTime start, LocalTime end) {
        requireOwner(volunteerId);
        service.addAvailability(volunteerId, day, start, end);
    }

    public void removeAvailability(int volunteerId, AvailabilitySlot slot) {
        requireOwner(volunteerId);
        service.removeAvailability(volunteerId, slot.getSlotId());
    }

    // ---- Tasks ----

    public List<Event> openEvents() { return service.openEvents(); }
    public List<VolunteerTask> getTasks() { return service.getAllTasks(); }
    public VolunteerTask getTask(int id) { return service.getTask(id); }

    public VolunteerTask createFundraiser(String title, LocalDateTime start, LocalDateTime end, double target) {
        FundraiserTask task = (FundraiserTask) service.prepareTask(TaskType.FUNDRAISER, title, start, end, currentUser);
        task.setTargetAmount(target);
        return task;
    }

    public VolunteerTask createWorkshop(String title, LocalDateTime start, LocalDateTime end,
                                        String topic, List<String> materials) {
        WorkshopTask task = (WorkshopTask) service.prepareTask(TaskType.WORKSHOP, title, start, end, currentUser);
        task.setTopic(topic);
        task.setMaterials(materials);
        return task;
    }

    public VolunteerTask createOutreach(String title, LocalDateTime start, LocalDateTime end,
                                        String area, String communityGroup) {
        OutreachTask task = (OutreachTask) service.prepareTask(TaskType.OUTREACH, title, start, end, currentUser);
        task.setTargetArea(area);
        task.setCommunityGroup(communityGroup);
        return task;
    }

    public void saveTask(VolunteerTask task) { service.saveTask(task, currentUser); }

    /** Template Method: returns the start report of the task. */
    public String startTask(int taskId) { return service.startTask(taskId, currentUser); }
    public void finishTask(int taskId) { service.finishTask(taskId, currentUser); }
    public void cancelTask(int taskId) { service.cancelTask(taskId, currentUser); }

    // ---- Assignments and hours ----

    public List<Volunteer> suitableVolunteers(int taskId) { requireAdmin(); return service.findSuitableVolunteers(taskId); }
    public String whyNotSuitable(int taskId) { requireAdmin(); return service.whyNotSuitable(taskId); }

    public void assign(int volunteerId, int taskId, String role) {
        service.assignTask(volunteerId, taskId, role, currentUser);
    }

    public VolunteerTask taskOfAssignment(int assignmentId) {
        requireAssignmentAccess(assignmentId);
        return service.getTask(service.getAssignment(assignmentId).getTaskId());
    }

    public List<VolunteerAssignment> getAssignments() {
        return admin() ? service.getAllAssignments() : service.getHistory(currentUser.getUserId());
    }
    public void accept(int assignmentId) {
        requireAssignmentAccess(assignmentId);
        service.acceptAssignment(assignmentId);
    }
    public void decline(int assignmentId) {
        requireAssignmentAccess(assignmentId);
        service.declineAssignment(assignmentId);
    }
    public void complete(int assignmentId) { service.completeAssignment(assignmentId, currentUser); }
    public void cancelAssignment(int assignmentId) { service.cancelAssignment(assignmentId, currentUser); }

    public void logHours(int assignmentId, LocalDate date, double hours) {
        requireAssignmentAccess(assignmentId);
        service.recordHours(assignmentId, date, hours);
    }

    public List<VolunteerHourRecord> getHourRecords() {
        return admin() ? service.getAllHourRecords() : service.getHourRecords(currentUser.getUserId());
    }

    // ---- Certificates ----

    public VolunteerCertificate issueCertificate(int volunteerId, CertificateType type) {
        return service.issueCertificate(volunteerId, type, currentUser);
    }

    public List<VolunteerCertificate> getCertificates(int volunteerId) { requireOwner(volunteerId); return service.getCertificates(volunteerId); }
}
