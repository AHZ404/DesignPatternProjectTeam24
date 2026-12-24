package volunteer.command;

import java.util.List;

/** DESIGN PATTERN: Command (Command interface). An action stored as an object, so it can be run, undone and logged. */
public interface Command {
    void execute();
    void undo();
    String description();

    /** The lines written to the log. A macro returns one line for each command inside it. */
    default List<String> logEntries() { return List.of(description()); }
}
