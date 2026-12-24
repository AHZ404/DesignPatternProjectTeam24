package volunteer.command;

import java.util.ArrayList;
import java.util.List;

/** DESIGN PATTERN: Command (Macro Command). Runs several commands as one, and undoes them in reverse order. */
public final class MacroCommand implements Command {
    private final List<Command> commands;

    public MacroCommand(List<Command> commands) {
        if (commands.isEmpty()) throw new IllegalArgumentException("A macro needs at least one command.");
        this.commands = List.copyOf(commands);
    }

    @Override
    public void execute() {
        for (Command command : commands) command.execute();
    }

    @Override
    public void undo() {
        for (int i = commands.size() - 1; i >= 0; i--) commands.get(i).undo();
    }

    @Override
    public List<String> logEntries() {
        List<String> entries = new ArrayList<>();
        for (Command command : commands) entries.addAll(command.logEntries());
        return entries;
    }

    @Override
    public String description() { return String.join(" | ", logEntries()); }
}
