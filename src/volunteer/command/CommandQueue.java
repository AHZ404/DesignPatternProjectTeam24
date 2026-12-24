package volunteer.command;

import database.JsonRepository;

import java.util.Collections;
import java.util.List;

/** DESIGN PATTERN: Command (Queue). Saved requests that wait to be run later, oldest first. */
public final class CommandQueue {
    private final JsonRepository db;
    private final CommandLog log;

    public CommandQueue(JsonRepository db, CommandLog log) {
        this.db = db;
        this.log = log;
    }

    public void add(DecisionRequest request) {
        db.update(data -> {
            for (DecisionRequest waiting : data.pendingDecisions) {
                if (!Collections.disjoint(request.ids, waiting.ids))
                    throw new IllegalStateException("One of these records is already in the queue.");
            }
            return data.pendingDecisions.add(request);
        });
    }

    public List<DecisionRequest> waiting() {
        return db.read(data -> List.copyOf(data.pendingDecisions));
    }

    public void discardFirst() { log.note("Discarded", removeFirst().toString()); }

    DecisionRequest removeFirst() {
        return db.update(data -> {
            if (data.pendingDecisions.isEmpty()) throw new IllegalStateException("The queue is empty.");
            return data.pendingDecisions.remove(0);
        });
    }
}
