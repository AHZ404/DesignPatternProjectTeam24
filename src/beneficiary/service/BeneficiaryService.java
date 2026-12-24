package beneficiary.service;

import beneficiary.model.AssistanceRequest;
import beneficiary.model.Beneficiary;
import beneficiary.model.ImpactRecord;
import beneficiary.model.NeedAssessment;
import beneficiary.model.Resource;
import beneficiary.model.ResourceDistribution;
import beneficiary.model.ServiceRecord;
import database.JsonRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Business rules for beneficiaries, needs, requests, inventory, aid and impact. */
public final class BeneficiaryService {
    private final JsonRepository repository;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public BeneficiaryService(JsonRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    private static String now() {
        return LocalDateTime.now().format(FORMATTER);
    }

    // --- BENEFICIARY CRUD ---
    public Beneficiary register(String name, String contact, String address) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name required");
        return repository.update(db -> {
            Beneficiary b = new Beneficiary(db.nextUserId++, name.trim(), contact.trim(), address.trim(), Beneficiary.Status.PENDING);
            db.beneficiaries.put(b.getId(), b);
            return b;
        });
    }

    public List<Beneficiary> listBeneficiaries(String query) {
        return repository.read(db -> {
            if (query == null || query.isBlank()) return new ArrayList<>(db.beneficiaries.values());
            String q = query.trim().toLowerCase();
            List<Beneficiary> result = new ArrayList<>();
            for (Beneficiary b : db.beneficiaries.values()) {
                if (String.valueOf(b.getId()).contains(q) ||
                        b.getName().toLowerCase().contains(q) ||
                        b.getContact().toLowerCase().contains(q)) {
                    result.add(b);
                }
            }
            return result;
        });
    }

    public void update(int id, String name, String contact, String address) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Name required");
        repository.update(db -> {
            Beneficiary existing = db.beneficiaries.get(id);
            if (existing == null) throw new IllegalArgumentException("Beneficiary not found ID: " + id);
            Beneficiary updated = new Beneficiary(id, name, contact, address, existing.getStatus());
            db.beneficiaries.put(id, updated);
            return null;
        });
    }

    public void deleteBeneficiary(int id) {
        repository.update(db -> {
            if (!db.beneficiaries.containsKey(id)) throw new IllegalArgumentException("Beneficiary not found ID: " + id);
            if (db.needs.values().stream().anyMatch(n -> n.getBeneficiaryId() == id)
                    || db.requests.values().stream().anyMatch(q -> q.getBeneficiaryId() == id)
                    || db.distributions.values().stream().anyMatch(d -> d.getBeneficiaryId() == id)
                    || db.services.values().stream().anyMatch(s -> s.getBeneficiaryId() == id)
                    || db.impacts.values().stream().anyMatch(i -> i.getBeneficiaryId() == id))
                throw new IllegalStateException("This beneficiary has recorded history and cannot be deleted.");
            if (db.registrations.values().stream().anyMatch(r ->
                    r.belongsTo(communication.model.RecipientRole.BENEFICIARY, id)))
                throw new IllegalStateException("This account has event tickets. Keep it for attendance history.");
            db.beneficiaries.remove(id);
            return null;
        });
    }

    public void setStatus(int id, Beneficiary.Status status) {
        repository.update(db -> {
            Beneficiary existing = db.beneficiaries.get(id);
            if (existing == null) throw new IllegalArgumentException("Beneficiary not found ID: " + id);
            Beneficiary updated = new Beneficiary(id, existing.getName(), existing.getContact(), existing.getAddress(), status);
            db.beneficiaries.put(id, updated);
            return null;
        });
    }

    // --- NEEDS & REQUESTS CRUD ---
    public NeedAssessment addNeeds(int beneficiaryId, String resourceNeeds, String serviceNeeds, String notes) {
        return repository.update(db -> {
            if (!db.beneficiaries.containsKey(beneficiaryId)) throw new IllegalArgumentException("Beneficiary not found");
            NeedAssessment n = new NeedAssessment(db.nextId++, beneficiaryId, resourceNeeds, serviceNeeds, notes, now());
            db.needs.put(n.getId(), n);
            return n;
        });
    }

    public List<NeedAssessment> listNeeds() {
        return repository.read(db -> new ArrayList<>(db.needs.values()));
    }

    public AssistanceRequest requestResource(int beneficiaryId, int resourceId, int quantity, String description) {
        if (quantity <= 0)
            throw new IllegalArgumentException("Request a positive quantity.");
        return repository.update(db -> {
            if (!db.beneficiaries.containsKey(beneficiaryId)) throw new IllegalArgumentException("Beneficiary not found");
            if (!db.resources.containsKey(resourceId)) throw new IllegalArgumentException("Resource not found");
            AssistanceRequest r = new AssistanceRequest(
                    db.nextId++, beneficiaryId, AssistanceRequest.Type.RESOURCE, resourceId,
                    quantity, 0, description, AssistanceRequest.Status.PENDING, now()
            );
            db.requests.put(r.getId(), r);
            return r;
        });
    }

    public AssistanceRequest requestService(int beneficiaryId, String description) {
        if (description == null || description.isBlank())
            throw new IllegalArgumentException("Describe the requested service.");
        return repository.update(db -> {
            if (!db.beneficiaries.containsKey(beneficiaryId)) throw new IllegalArgumentException("Beneficiary not found");
            AssistanceRequest r = new AssistanceRequest(
                    db.nextId++, beneficiaryId, AssistanceRequest.Type.SERVICE, 0,
                    1, 0, description, AssistanceRequest.Status.PENDING, now()
            );
            db.requests.put(r.getId(), r);
            return r;
        });
    }

    public List<AssistanceRequest> listRequests() {
        return repository.read(db -> new ArrayList<>(db.requests.values()));
    }

    public void cancelRequest(int requestId) {
        repository.update(db -> {
            AssistanceRequest r = db.requests.get(requestId);
            if (r == null) throw new IllegalArgumentException("Request not found ID: " + requestId);
            requireOpen(r);
            AssistanceRequest cancelled = new AssistanceRequest(
                    r.getId(), r.getBeneficiaryId(), r.getType(), r.getResourceId(),
                    r.getQuantity(), r.getFulfilledQuantity(), r.getDescription(), AssistanceRequest.Status.CANCELLED, r.getCreatedAt()
            );
            db.requests.put(requestId, cancelled);
            return null;
        });
    }

    // --- INVENTORY / RESOURCE CRUD ---
    public Resource addResource(String name, String category, int stock) {
        if (stock < 0 || name.isBlank() || category.isBlank())
            throw new IllegalArgumentException("Enter a name, category and non-negative stock.");
        return repository.update(db -> {
            Resource r = new Resource(db.nextId++, name, category, stock);
            db.resources.put(r.getId(), r);
            return r;
        });
    }

    public List<Resource> listResources() {
        return repository.read(db -> new ArrayList<>(db.resources.values()));
    }

    public void restock(int resourceId, int amount) {
        if (amount <= 0)
            throw new IllegalArgumentException("Restock quantity must be positive.");
        repository.update(db -> {
            Resource existing = db.resources.get(resourceId);
            if (existing == null) throw new IllegalArgumentException("Resource not found");
            Resource updated = new Resource(resourceId, existing.getName(), existing.getCategory(), Math.addExact(existing.getStock(), amount));
            db.resources.put(resourceId, updated);
            return null;
        });
    }

    public void deleteResource(int resourceId) {
        repository.update(db -> {
            if (!db.resources.containsKey(resourceId)) throw new IllegalArgumentException("Resource not found");
            if (db.requests.values().stream().anyMatch(q -> q.getResourceId() == resourceId)
                    || db.distributions.values().stream().anyMatch(d -> d.getResourceId() == resourceId)
                    || db.donations.values().stream().anyMatch(d -> d.getResourceId() == resourceId))
                throw new IllegalStateException("Resource linked to a request, distribution or donation.");
            db.resources.remove(resourceId);
            return null;
        });
    }

    private static void requireOpen(AssistanceRequest request) {
        if (!AssistanceRequest.isOpen(request))
            throw new IllegalStateException("This request is already " + request.getStatus());
    }

    // ID zero denotes direct assistance without a request. Validate before changing stock.
    private static void fulfill(database.Database db, int id, int beneficiaryId,
                                AssistanceRequest.Type type, int resourceId, int quantity) {
        if (id == 0) return;
        AssistanceRequest q = db.requests.get(id);
        if (q == null) throw new IllegalArgumentException("Request not found.");
        requireOpen(q);
        if (q.getBeneficiaryId() != beneficiaryId || q.getType() != type || q.getResourceId() != resourceId)
            throw new IllegalArgumentException("Request does not match this beneficiary or kind of aid.");
        if (quantity > q.getQuantity() - q.getFulfilledQuantity())
            throw new IllegalArgumentException("Quantity exceeds the remaining request.");
        int total = q.getFulfilledQuantity() + quantity;
        AssistanceRequest.Status status = total == q.getQuantity()
                ? AssistanceRequest.Status.FULFILLED : AssistanceRequest.Status.IN_PROGRESS;
        db.requests.put(id, new AssistanceRequest(id, beneficiaryId, type, resourceId,
                q.getQuantity(), total, q.getDescription(), status, q.getCreatedAt()));
    }

    public ResourceDistribution distribute(int beneficiaryId, int resourceId, int quantity, int requestId, String notes) {
        if (quantity <= 0)
            throw new IllegalArgumentException("Distribution quantity must be positive.");
        return repository.update(db -> {
            Beneficiary b = db.beneficiaries.get(beneficiaryId);
            if (b == null) throw new IllegalArgumentException("Beneficiary not found");
            Resource r = db.resources.get(resourceId);
            if (r == null) throw new IllegalArgumentException("Resource not found");

            if (r.getStock() < quantity) throw new IllegalArgumentException("Not enough stock: only " + r.format(r.getStock()) + " available.");

            fulfill(db, requestId, beneficiaryId, AssistanceRequest.Type.RESOURCE, resourceId, quantity);
            db.resources.put(resourceId, new Resource(resourceId, r.getName(), r.getCategory(), r.getStock() - quantity));
            ResourceDistribution dist = new ResourceDistribution(db.nextId++, beneficiaryId, resourceId, quantity, requestId, notes, now());
            db.distributions.put(dist.getId(), dist);
            return dist;
        });
    }

    public List<ResourceDistribution> listDistributions() {
        return repository.read(db -> new ArrayList<>(db.distributions.values()));
    }

    // --- SERVICES & IMPACT CRUD ---
    public ServiceRecord recordService(int beneficiaryId, String serviceName, int requestId, String notes) {
        if (serviceName == null || serviceName.isBlank())
            throw new IllegalArgumentException("Enter a service name.");
        return repository.update(db -> {
            if (!db.beneficiaries.containsKey(beneficiaryId)) throw new IllegalArgumentException("Beneficiary not found");
            fulfill(db, requestId, beneficiaryId, AssistanceRequest.Type.SERVICE, 0, 1);
            ServiceRecord s = new ServiceRecord(db.nextId++, beneficiaryId, requestId, serviceName, notes, now());
            db.services.put(s.getId(), s);
            return s;
        });
    }

    public List<ServiceRecord> listServices() {
        return repository.read(db -> new ArrayList<>(db.services.values()));
    }

    public ImpactRecord recordImpact(int beneficiaryId, String outcome, String notes) {
        if (outcome == null || outcome.isBlank())
            throw new IllegalArgumentException("Enter an outcome.");
        return repository.update(db -> {
            if (!db.beneficiaries.containsKey(beneficiaryId)) throw new IllegalArgumentException("Beneficiary not found");
            ImpactRecord imp = new ImpactRecord(db.nextId++, beneficiaryId, outcome, notes, now());
            db.impacts.put(imp.getId(), imp);
            return imp;
        });
    }

    public List<ImpactRecord> listImpacts() {
        return repository.read(db -> new ArrayList<>(db.impacts.values()));
    }

    public String history(int beneficiaryId) {
        return repository.read(db -> {
            StringBuilder sb = new StringBuilder("Assistance history: " + db.beneficiaries.get(beneficiaryId).getName() + "\n\n");
            sb.append("DISTRIBUTIONS:\n");
            for (ResourceDistribution d : db.distributions.values()) {
                if (d.getBeneficiaryId() == beneficiaryId) {
                    Resource r = db.resources.get(d.getResourceId());
                    sb.append("- ").append(d.getCreatedAt()).append(": ").append(r.getName())
                            .append(" x ").append(r.format(d.getQuantity())).append("\n");
                }
            }
            sb.append("\nSERVICES:\n");
            for (ServiceRecord s : db.services.values()) {
                if (s.getBeneficiaryId() == beneficiaryId) {
                    sb.append("- ").append(s.getCreatedAt()).append(": ").append(s.getServiceName()).append("\n");
                }
            }
            return sb.toString();
        });
    }

    public String impactSummary(int beneficiaryId) {
        return repository.read(db -> {
            StringBuilder sb = new StringBuilder("Impact summary: " + db.beneficiaries.get(beneficiaryId).getName() + "\n\n");
            for (ImpactRecord i : db.impacts.values()) {
                if (i.getBeneficiaryId() == beneficiaryId) {
                    sb.append("- ").append(i.getCreatedAt()).append(": ").append(i.getOutcome()).append("\n");
                }
            }
            return sb.toString();
        });
    }
}
