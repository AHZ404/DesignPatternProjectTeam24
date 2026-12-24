package volunteer.command;

/** DESIGN PATTERN: Command (Null Object). Fills an empty slot of the invoker, so pressing it does nothing. */
public final class NoCommand implements Command {
    @Override public void execute() { }
    @Override public void undo() { }
    @Override public String description() { return "Empty"; }
}
