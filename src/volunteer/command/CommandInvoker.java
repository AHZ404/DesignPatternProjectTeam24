package volunteer.command;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * DESIGN PATTERN: Command (Invoker). Works like a remote control: each slot has an "on" command (approve)
 * and an "off" command (reject). It runs commands without knowing what they do, and remembers them for undo and redo.
 */
public final class CommandInvoker {
    public static final int SELECTED = 0; // slot for the rows selected in the table
    public static final int PINNED = 1;   // slot for the rows the coordinator pinned

    private final Command[] onCommands = new Command[2];
    private final Command[] offCommands = new Command[2];
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final CommandLog log;
    private final CommandQueue queue;

    public CommandInvoker(CommandLog log, CommandQueue queue) {
        this.log = log;
        this.queue = queue;
        Arrays.fill(onCommands, new NoCommand());
        Arrays.fill(offCommands, new NoCommand());
    }

    public void setCommand(int slot, Command onCommand, Command offCommand) {
        onCommands[slot] = onCommand;
        offCommands[slot] = offCommand;
    }

    public void pressOn(int slot) { run(onCommands[slot]); }
    public void pressOff(int slot) { run(offCommands[slot]); }

    private void run(Command command) {
        if (command instanceof NoCommand) {
            command.execute();
            return; // An empty slot leaves the log and undo history unchanged.
        }
        log.record("Execute", command, command::execute);
        remember(command);
    }

    /** Runs the command built from the oldest queued request, and takes that request out of the queue. */
    public void runQueued(Command command) {
        log.record("Queued", command, () -> {
            // Both steps are in the same transaction. Failure restores the request.
            queue.removeFirst();
            command.execute();
        });
        remember(command);
    }

    private void remember(Command command) {
        undoStack.push(command);
        redoStack.clear();
    }

    public void undo() {
        if (undoStack.isEmpty()) throw new IllegalStateException("There is nothing to undo.");
        Command command = undoStack.peek();
        log.record("Undo", command, command::undo);
        redoStack.push(undoStack.pop());
    }

    public void redo() {
        if (redoStack.isEmpty()) throw new IllegalStateException("There is nothing to redo.");
        Command command = redoStack.peek();
        log.record("Redo", command, command::execute);
        undoStack.push(redoStack.pop());
    }
}
