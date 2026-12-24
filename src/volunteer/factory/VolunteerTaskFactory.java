package volunteer.factory;

import volunteer.template.FundraiserTask;
import volunteer.template.OutreachTask;
import volunteer.template.TaskType;
import volunteer.template.VolunteerTask;
import volunteer.template.WorkshopTask;

import java.time.LocalDateTime;

/** DESIGN PATTERN: Factory. The only place that decides which VolunteerTask class to create. */
public class VolunteerTaskFactory {
    public VolunteerTask createTask(TaskType type, String title, LocalDateTime start, LocalDateTime end) {
        return switch (type) {
            case FUNDRAISER -> new FundraiserTask(title, start, end);
            case WORKSHOP   -> new WorkshopTask(title, start, end);
            case OUTREACH   -> new OutreachTask(title, start, end);
        };
    }
}
