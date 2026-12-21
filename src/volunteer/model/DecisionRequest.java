package volunteer.model;

import java.util.ArrayList;
import java.util.List;

/** Durable parameters only. Never serialize a live service, controller or command. */
public final class DecisionRequest {
    public int actorId;
    public boolean approve;
    public List<Integer> ids = new ArrayList<>();

    private DecisionRequest() { } // Jackson

    public DecisionRequest(int actorId, boolean approve, List<Integer> ids) {
        this.actorId = actorId;
        this.approve = approve;
        this.ids.addAll(ids);
    }

    @Override
    public String toString() {
        return (approve ? "Approve " : "Reject ") + "hour records " + ids;
    }
}
