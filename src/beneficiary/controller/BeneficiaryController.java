package beneficiary.controller;

import beneficiary.model.AssistanceRequest;
import beneficiary.model.Beneficiary;
import beneficiary.model.ImpactRecord;
import beneficiary.model.NeedAssessment;
import beneficiary.model.Resource;
import beneficiary.model.ResourceDistribution;
import beneficiary.model.ServiceRecord;
import beneficiary.service.BeneficiaryService;

import java.util.List;

/** MVC Controller: UI events go here, delegating to BeneficiaryService. */
public final class BeneficiaryController {
    private final BeneficiaryService service;

    private final Integer ownerId;

    /** Admin screens can manage all beneficiaries. */
    public BeneficiaryController(BeneficiaryService service) {
        this(service, null);
    }

    public BeneficiaryController(BeneficiaryService service, Integer ownerId) {
        this.service = service;
        this.ownerId = ownerId;
    }

    private boolean visible(int id) { return ownerId == null || ownerId == id; }

    private void requireOwner(int id) {
        if (!visible(id)) throw new SecurityException("Select your own account.");
    }

    private void requireAdmin() {
        if (ownerId != null) throw new SecurityException("Administrator access required.");
    }

    public Beneficiary register(String name, String contact, String address) {
        requireAdmin();
        return service.register(name, contact, address);
    }

    public void update(int id, String name, String contact, String address) {
        requireOwner(id);
        service.update(id, name, contact, address);
    }

    public void deleteBeneficiary(int id) {
        requireOwner(id);
        service.deleteBeneficiary(id);
    }

    public void deleteResource(int resourceId) {
        requireAdmin();
        service.deleteResource(resourceId);
    }

    public void setStatus(int id, Beneficiary.Status status) {
        requireAdmin();
        service.setStatus(id, status);
    }

    public List<Beneficiary> listBeneficiaries(String search) {
        return service.listBeneficiaries(search).stream().filter(item -> visible(item.getId())).toList();
    }

    public NeedAssessment addNeeds(int id, String resources, String services, String notes) {
        requireOwner(id);
        return service.addNeeds(id, resources, services, notes);
    }

    public List<NeedAssessment> listNeeds() {
        return service.listNeeds().stream().filter(item -> visible(item.getBeneficiaryId())).toList();
    }

    public AssistanceRequest requestResource(int beneficiaryId, int resourceId, int qty, String desc) {
        requireOwner(beneficiaryId);
        return service.requestResource(beneficiaryId, resourceId, qty, desc);
    }

    public AssistanceRequest requestService(int beneficiaryId, String desc) {
        requireOwner(beneficiaryId);
        return service.requestService(beneficiaryId, desc);
    }

    public void cancelRequest(int requestId) {
        if (listRequests().stream().noneMatch(r -> r.getId() == requestId))
            throw new IllegalArgumentException("Select a request from your list.");
        service.cancelRequest(requestId);
    }

    public List<AssistanceRequest> listRequests() {
        return service.listRequests().stream().filter(item -> visible(item.getBeneficiaryId())).toList();
    }

    public Resource addResource(String name, String category, int initial) {
        requireAdmin();
        return service.addResource(name, category, initial);
    }

    public void restock(int resourceId, int qty) {
        requireAdmin();
        service.restock(resourceId, qty);
    }

    public List<Resource> listResources() {
        return service.listResources();
    }

    public ResourceDistribution distribute(int beneficiaryId, int resourceId, int qty, int requestId, String notes) {
        requireAdmin();
        return service.distribute(beneficiaryId, resourceId, qty, requestId, notes);
    }

    public List<ResourceDistribution> listDistributions() {
        return service.listDistributions().stream().filter(item -> visible(item.getBeneficiaryId())).toList();
    }

    public ServiceRecord recordService(int beneficiaryId, String name, int requestId, String notes) {
        requireAdmin();
        return service.recordService(beneficiaryId, name, requestId, notes);
    }

    public List<ServiceRecord> listServices() {
        return service.listServices().stream().filter(item -> visible(item.getBeneficiaryId())).toList();
    }

    public ImpactRecord recordImpact(int beneficiaryId, String outcome, String notes) {
        requireAdmin();
        return service.recordImpact(beneficiaryId, outcome, notes);
    }

    public List<ImpactRecord> listImpacts() {
        return service.listImpacts().stream().filter(item -> visible(item.getBeneficiaryId())).toList();
    }

    public String impactSummary(int beneficiaryId) {
        requireOwner(beneficiaryId);
        return service.impactSummary(beneficiaryId);
    }

    public String history(int beneficiaryId) {
        requireOwner(beneficiaryId);
        return service.history(beneficiaryId);
    }

    public String beneficiaryName(int id) {
        return listBeneficiaries("").stream().filter(b -> b.getId() == id)
                .map(Beneficiary::getName).findFirst().orElse("(deleted)");
    }

    public Beneficiary getBeneficiary(int id) {
        return listBeneficiaries("").stream().filter(b -> b.getId() == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Beneficiary not found."));
    }

    public Resource getResource(int id) {
        return listResources().stream().filter(r -> r.getId() == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Resource not found."));
    }
}
