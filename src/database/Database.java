package database;

import beneficiary.model.*;
import communication.model.Message;
import donation.model.*;
import volunteer.model.Volunteer;
import volunteer.model.VolunteerAssignment;
import volunteer.model.VolunteerCertificate;
import volunteer.model.VolunteerHourRecord;
import volunteer.model.VolunteerTask;
import java.io.Serializable;
import java.util.*;

public class Database implements Serializable {
    private static final long serialVersionUID = 1L;

    // Unified counter for all human user entities (Donors & Beneficiaries)
    public int nextUserId = 1;

    // Counter for transaction & inventory records
    public int nextId = 1;
    public int nextDonationId = 1;
    public int nextMessageId = 1;

    // Beneficiary Module
    public Map<Integer, Beneficiary> beneficiaries = new LinkedHashMap<>();
    public Map<Integer, NeedAssessment> needs = new LinkedHashMap<>();
    public Map<Integer, AssistanceRequest> requests = new LinkedHashMap<>();
    public Map<Integer, Resource> resources = new LinkedHashMap<>();
    public Map<Integer, ResourceDistribution> distributions = new LinkedHashMap<>();
    public Map<Integer, ServiceRecord> services = new LinkedHashMap<>();
    public Map<Integer, ImpactRecord> impacts = new LinkedHashMap<>();

    // Donation Module
    public Map<Integer, Donor> donors = new LinkedHashMap<>();
    public Map<Integer, Donation> donations = new LinkedHashMap<>();

    public Map<Integer, Volunteer> volunteers = new LinkedHashMap<>();
    public Map<Integer, VolunteerTask> volunteerTasks = new LinkedHashMap<>();
    public Map<Integer, VolunteerAssignment> volunteerAssignments = new LinkedHashMap<>();
    public Map<Integer, VolunteerHourRecord> volunteerHours = new LinkedHashMap<>();
    public Map<Integer, VolunteerCertificate> volunteerCertificates = new LinkedHashMap<>();

    // Event Management
    public Map<Integer, event.model.Event> events = new LinkedHashMap<>();
    public Map<Integer, event.model.EventRegistration> registrations = new LinkedHashMap<>();

    // Communication Module
    public Map<Integer, Message> messages = new LinkedHashMap<>();
    public List<volunteer.model.DecisionRequest> pendingDecisions = new ArrayList<>();
    public List<String> decisionLog = new ArrayList<>();

    public Database() { }
}