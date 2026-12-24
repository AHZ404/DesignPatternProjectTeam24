package volunteer.template;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** DESIGN PATTERN: Template Method (Concrete Class). Fills in the steps that differ. */
public class WorkshopTask extends VolunteerTask {
    private static final long serialVersionUID = 1L;

    private String topic = "";
    private List<String> materials = new ArrayList<>();

    private WorkshopTask() {
    }

    public WorkshopTask(String title, LocalDateTime start, LocalDateTime end) {
        super(title, start, end);
    }

    @Override
    public TaskType getType() {
        return TaskType.WORKSHOP;
    }

    @Override
    protected String startInstructions() {
        return "Set up the room and teach the topic: " + topic + ".";
    }

    /** Uses the hook: only a workshop has materials to prepare. */
    @Override
    protected String extraInstructions() {
        return materials.isEmpty() ? "" : "\nPrepare these materials: " + String.join(", ", materials) + ".";
    }

    @Override
    public String getTypeDetails() {
        return "Topic: " + topic;
    }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public List<String> getMaterials() { return materials; }
    public void setMaterials(List<String> materials) { this.materials = new ArrayList<>(materials); }
}
