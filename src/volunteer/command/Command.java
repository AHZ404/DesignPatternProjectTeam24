package volunteer.command;

import java.util.List;

public interface Command {
    void execute();
    void undo();
    String description();

    // A macro produces one log entry per child.
    default List<String> entries() { return List.of(description()); }
}
