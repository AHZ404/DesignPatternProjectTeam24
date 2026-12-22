package volunteer.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Arrays;

/** Two paired slots, one for the current selection and one for a pinned selection. */
public final class CommandInvoker {
    public static final int SELECTED = 0, PINNED = 1;
    private final Command[] on = new Command[2];
    private final Command[] off = new Command[2];
    private final Deque<Command> done = new ArrayDeque<>();
    private final Deque<Command> undone = new ArrayDeque<>();
    private final CommandJournal journal;

    public CommandInvoker(CommandJournal journal) {
        this.journal = journal;
        Arrays.fill(on, new NoCommand());
        Arrays.fill(off, new NoCommand());
    }

    public void setCommand(int slot, Command onCommand, Command offCommand) {
        on[slot] = onCommand;
        off[slot] = offCommand;
    }

    public void pressButton(int slot, boolean useOn) {
        execute(useOn ? on[slot] : off[slot], false);
    }

    public void executeQueued(Command command) { execute(command, true); }

    private void execute(Command command, boolean queued) {
        if (command instanceof NoCommand) return;
        journal.commit(queued ? "Queued" : "Execute", command, command::execute, queued);
        done.push(command);
        undone.clear();
    }

    public void undo() {
        if (done.isEmpty()) throw new IllegalStateException("Nothing to undo in this session.");
        Command last = done.peek();
        journal.commit("Undo", last, last::undo, false);
        undone.push(done.pop());
    }

    public void redo() {
        if (undone.isEmpty()) throw new IllegalStateException("Nothing to redo in this session.");
        Command next = undone.peek();
        journal.commit("Redo", next, next::execute, false);
        done.push(undone.pop());
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < on.length; i++)
            result.append("Slot ").append(i).append("  ").append(on[i].description())
                  .append(" / ").append(off[i].description()).append("\n");
        return result.toString();
    }
}
