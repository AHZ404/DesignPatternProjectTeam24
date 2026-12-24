package volunteer.template;

import java.time.LocalDateTime;

/** DESIGN PATTERN: Template Method (Concrete Class). Fills in the steps that differ. */
public class FundraiserTask extends VolunteerTask {
    private static final long serialVersionUID = 1L;

    private double targetAmount;

    private FundraiserTask() {
    }

    public FundraiserTask(String title, LocalDateTime start, LocalDateTime end) {
        super(title, start, end);
    }

    @Override
    public TaskType getType() {
        return TaskType.FUNDRAISER;
    }

    @Override
    protected String startInstructions() {
        return "Collect donations. The target is EGP " + targetAmount + ".";
    }

    @Override
    public String getTypeDetails() {
        return "Target: EGP " + targetAmount;
    }

    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) {
        if (targetAmount < 0) throw new IllegalArgumentException("Target amount cannot be negative.");
        this.targetAmount = targetAmount;
    }
}
