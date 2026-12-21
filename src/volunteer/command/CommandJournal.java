package volunteer.command;

import database.JsonRepository;
import volunteer.model.DecisionRequest;
import java.time.LocalDateTime;
import java.util.List;

/** The queue and decision log live alongside the data they describe. */
public final class CommandJournal {
    private final JsonRepository db;

    public CommandJournal(JsonRepository db) { this.db = db; }

    public void store(DecisionRequest request) {
        db.update(data -> {
            for (DecisionRequest other : data.pendingDecisions) {
                if (!java.util.Collections.disjoint(request.ids, other.ids))
                    throw new IllegalStateException("One of these records is already queued.");
            }
            return data.pendingDecisions.add(request);
        });
    }

    public List<DecisionRequest> load() {
        return db.read(data -> List.copyOf(data.pendingDecisions));
    }

    public List<String> history() {
        return db.read(data -> List.copyOf(data.decisionLog));
    }

    public void discardNext() {
        db.update(data -> {
            if (data.pendingDecisions.isEmpty()) throw new IllegalStateException("Queue is empty.");
            DecisionRequest removed = data.pendingDecisions.remove(0);
            return data.decisionLog.add(LocalDateTime.now().withNano(0) + "  Discarded • " + removed);
        });
    }

    // A crash leaves either the pending request or the saved result, never both.
    void commit(String action, Command command, Runnable operation, boolean fromQueue) {
        db.transaction(data -> {
            operation.run();
            if (fromQueue) data.pendingDecisions.remove(0);
            String prefix = LocalDateTime.now().withNano(0) + "  " + action + " • ";
            for (String entry : command.entries()) data.decisionLog.add(prefix + entry);
        });
    }
}
