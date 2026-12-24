package volunteer.command;

import java.util.ArrayList;
import java.util.List;

/** The saved form of a queued command: only plain data, so it can be stored in database.json. */
public final class DecisionRequest {
    public int actorId;
    public boolean approve;
    public List<Integer> ids = new ArrayList<>();

    private DecisionRequest() { } // for Jackson

    public DecisionRequest(int actorId, boolean approve, List<Integer> ids) {
        this.actorId = actorId;
        this.approve = approve;
        this.ids.addAll(ids);
    }

    @Override
    public String toString() {
        return (approve ? "Approve" : "Reject") + " hour records " + ids;
    }
}
