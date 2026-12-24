package volunteer.template;

import java.time.LocalDateTime;

/** DESIGN PATTERN: Template Method (Concrete Class). Fills in the steps that differ. */
public class OutreachTask extends VolunteerTask {
    private static final long serialVersionUID = 1L;

    private String targetArea = "";
    private String communityGroup = "";

    private OutreachTask() {
    }

    public OutreachTask(String title, LocalDateTime start, LocalDateTime end) {
        super(title, start, end);
    }

    @Override
    public TaskType getType() {
        return TaskType.OUTREACH;
    }

    @Override
    protected String startInstructions() {
        return "Go to " + targetArea + " and meet the community group: " + communityGroup + ".";
    }

    @Override
    public String getTypeDetails() {
        return "Area: " + targetArea;
    }

    public String getTargetArea() { return targetArea; }
    public void setTargetArea(String targetArea) { this.targetArea = targetArea; }
    public String getCommunityGroup() { return communityGroup; }
    public void setCommunityGroup(String communityGroup) { this.communityGroup = communityGroup; }
}
