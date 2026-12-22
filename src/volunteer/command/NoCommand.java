package volunteer.command;

/** Empty remote slots are safe to press. */
public final class NoCommand implements Command {
    public void execute() { }
    public void undo() { }
    public String description() { return "Empty"; }
}
