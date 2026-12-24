package volunteer.template;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** DESIGN PATTERN: Template Method (Abstract Class). See startTask(). Also the product made by VolunteerTaskFactory. */
public abstract class VolunteerTask implements Serializable {
    private static final long serialVersionUID = 1L;

    protected int taskId;
    protected String title;
    protected String description = "";
    protected LocalDateTime startTime;
    protected LocalDateTime endTime;
    protected String location = "";
    protected List<String> requiredSkills = new ArrayList<>();
    protected int maxVolunteers = 1;
    protected TaskStatus status = TaskStatus.OPEN;
    protected Integer eventId;
    protected int activeAssignments;

    protected VolunteerTask() {
    }

    protected VolunteerTask(String title, LocalDateTime startTime, LocalDateTime endTime) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Task title is required.");
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Task end time must be after its start time.");
        }
        this.title = title.trim();
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public boolean overlaps(VolunteerTask other) {
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    public boolean isFull() {
        return activeAssignments >= maxVolunteers;
    }

    public void placeTaken() {
        activeAssignments++;
        if (isFull()) status = TaskStatus.FULL;
    }

    public void placeFreed() {
        if (activeAssignments > 0) activeAssignments--;
        if (status == TaskStatus.FULL && !isFull()) status = TaskStatus.OPEN;
    }

    public abstract TaskType getType();

    /**
     * TEMPLATE METHOD: the fixed steps for starting any task. It is final, so subclasses cannot change the order.
     * It returns a start report, which the Tasks screen shows to the coordinator.
     */
    public final String startTask() {
        checkCanStart();                                  // step 1: same for every task
        status = TaskStatus.IN_PROGRESS;                  // step 2: same for every task
        String report = "Task started: " + title + "\n"
                + startInstructions();                    // step 3: different for each task type
        return report + extraInstructions();              // step 4: optional hook
    }

    private void checkCanStart() {
        if (status != TaskStatus.OPEN && status != TaskStatus.FULL)
            throw new IllegalStateException("Cannot start a task that is " + status + ".");
    }

    /** Abstract step: every task type must say what its team should do. */
    protected abstract String startInstructions();

    /** Hook: empty by default. A subclass overrides it only if it has something to add. */
    protected String extraInstructions() { return ""; }

    public abstract String getTypeDetails();

    public int getTaskId() { return taskId; }
    public void setTaskId(int taskId) { this.taskId = taskId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public List<String> getRequiredSkills() { return Collections.unmodifiableList(requiredSkills); }
    public void setRequiredSkills(List<String> skills) { this.requiredSkills = new ArrayList<>(skills); }
    public int getMaxVolunteers() { return maxVolunteers; }
    public void setMaxVolunteers(int maxVolunteers) {
        if (maxVolunteers < 1) throw new IllegalArgumentException("A task needs at least 1 volunteer place.");
        this.maxVolunteers = maxVolunteers;
    }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public Integer getEventId() { return eventId; }
    public void setEventId(Integer eventId) { this.eventId = eventId; }
    public int getActiveAssignments() { return activeAssignments; }

    @Override
    public String toString() {
        return title;
    }
}
