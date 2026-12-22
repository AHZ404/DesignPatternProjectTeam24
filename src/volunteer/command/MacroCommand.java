package volunteer.command;

import java.util.Arrays;
import java.util.List;

/** The invoker commits the entire macro in one database transaction. */
public final class MacroCommand implements Command {
    private final Command[] commands;

    public MacroCommand(Command... commands) {
        if (commands.length == 0) throw new IllegalArgumentException("Empty macro.");
        this.commands = commands.clone();
    }

    @Override
    public void execute() {
        for (Command command : commands) command.execute();
    }

    @Override
    public void undo() {
        for (int i = commands.length - 1; i >= 0; i--) commands[i].undo();
    }

    @Override
    public List<String> entries() {
        return Arrays.stream(commands).flatMap(c -> c.entries().stream()).toList();
    }

    @Override
    public String description() { return String.join(" | ", entries()); }
}
