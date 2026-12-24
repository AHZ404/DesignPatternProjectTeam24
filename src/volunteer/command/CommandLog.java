package volunteer.command;

import database.JsonRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** DESIGN PATTERN: Command (Logging). Every executed, undone or redone command is written to the saved log. */
public final class CommandLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final JsonRepository db;

    public CommandLog(JsonRepository db) { this.db = db; }

    /** Does the work and logs it in one transaction. If the work fails, nothing is saved or logged. */
    void record(String action, Command command, Runnable work) {
        db.transaction(data -> {
            work.run();
            for (String entry : command.logEntries()) data.decisionLog.add(line(action, entry));
        });
    }

    void note(String action, String text) {
        db.update(data -> data.decisionLog.add(line(action, text)));
    }

    public List<String> entries() {
        return db.read(data -> List.copyOf(data.decisionLog));
    }

    private static String line(String action, String text) {
        return LocalDateTime.now().format(TIME) + "  " + action + " • " + text;
    }
}
