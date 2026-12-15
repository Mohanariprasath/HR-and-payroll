package com.workpulse.erp.hrlifecycle.service;

import com.workpulse.erp.common.exception.BusinessRuleException;
import com.workpulse.erp.common.exception.ConflictException;
import com.workpulse.erp.common.exception.ResourceNotFoundException;
import com.workpulse.erp.hr.entity.Department;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.repository.DepartmentRepository;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import com.workpulse.erp.hrlifecycle.dto.AdvanceCandidateRequest;
import com.workpulse.erp.hrlifecycle.dto.CandidateResponse;
import com.workpulse.erp.hrlifecycle.dto.ClearNocRequest;
import com.workpulse.erp.hrlifecycle.dto.CompanyDocumentResponse;
import com.workpulse.erp.hrlifecycle.dto.CreateCandidateRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateCompanyDocumentRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateRecruitmentRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateRelieveRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateSupportRequest;
import com.workpulse.erp.hrlifecycle.dto.DepartmentNocResponse;
import com.workpulse.erp.hrlifecycle.dto.RecruitmentRequestResponse;
import com.workpulse.erp.hrlifecycle.dto.RelieveRequestResponse;
import com.workpulse.erp.hrlifecycle.dto.SettleFnfRequest;
import com.workpulse.erp.hrlifecycle.dto.SupportResponse;
import com.workpulse.erp.hrlifecycle.entity.Candidate;
import com.workpulse.erp.hrlifecycle.entity.CandidateStage;
import com.workpulse.erp.hrlifecycle.entity.CompanyDocument;
import com.workpulse.erp.hrlifecycle.entity.DepartmentNoc;
import com.workpulse.erp.hrlifecycle.entity.DocumentCategory;
import com.workpulse.erp.hrlifecycle.entity.RecruitmentRequest;
import com.workpulse.erp.hrlifecycle.entity.RecruitmentStatus;
import com.workpulse.erp.hrlifecycle.entity.RelieveRequest;
import com.workpulse.erp.hrlifecycle.entity.RelieveStatus;
import com.workpulse.erp.hrlifecycle.entity.SupportAccommodation;
import com.workpulse.erp.hrlifecycle.entity.SupportStatus;
import com.workpulse.erp.hrlifecycle.repository.CandidateRepository;
import com.workpulse.erp.hrlifecycle.repository.CompanyDocumentRepository;
import com.workpulse.erp.hrlifecycle.repository.DepartmentNocRepository;
import com.workpulse.erp.hrlifecycle.repository.RecruitmentRequestRepository;
import com.workpulse.erp.hrlifecycle.repository.RelieveRequestRepository;
import com.workpulse.erp.hrlifecycle.repository.SupportAccommodationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service layer for the HR Lifecycle module covering:
 * <ol>
 *   <li>Recruitment: requisitions, candidate tracking, stage progression, and auto-creating an {@link Employee} on {@code JOINED}.</li>
 *   <li>Admin Documents &amp; Support: company/employee document registry and support/accommodation tickets.</li>
 *   <li>Relieve (Offboarding): initiating exit, auto-creating 3 department NOCs, clearing NOCs, and F&amp;F settlement.</li>
 * </ol>
 */
@Service
public class HrLifecycleService {

    /** Default departments that must grant No-Objection Certificates during employee offboarding. */
    private static final List<String> DEFAULT_NOC_DEPARTMENTS = List.of("HR", "IT & Assets", "Finance");
    /** Statuses considered "in-flight" so an employee cannot have two concurrent relieve requests. */
    private static final List<RelieveStatus> ACTIVE_RELIEVE_STATUSES = List.of(
            RelieveStatus.INITIATED,
            RelieveStatus.NOC_PENDING,
            RelieveStatus.NOC_CLEARED,
            RelieveStatus.FNF_SETTLED
    );

    private final RecruitmentRequestRepository recruitmentRequestRepository;
    private final CandidateRepository candidateRepository;
    private final CompanyDocumentRepository companyDocumentRepository;
    private final RelieveRequestRepository relieveRequestRepository;
    private final DepartmentNocRepository departmentNocRepository;
    private final SupportAccommodationRepository supportAccommodationRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public HrLifecycleService(
            RecruitmentRequestRepository recruitmentRequestRepository,
            CandidateRepository candidateRepository,
            CompanyDocumentRepository companyDocumentRepository,
            RelieveRequestRepository relieveRequestRepository,
            DepartmentNocRepository departmentNocRepository,
            SupportAccommodationRepository supportAccommodationRepository,
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository
    ) {
        this.recruitmentRequestRepository = recruitmentRequestRepository;
        this.candidateRepository = candidateRepository;
        this.companyDocumentRepository = companyDocumentRepository;
        this.relieveRequestRepository = relieveRequestRepository;
        this.departmentNocRepository = departmentNocRepository;
        this.supportAccommodationRepository = supportAccommodationRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    // -------------------------------------------------------------------------
    // Pillar 1: Recruitment
    // -------------------------------------------------------------------------

    /**
     * Creates a new recruitment requisition in {@code OPEN} status.
     */
    @Transactional
    public RecruitmentRequestResponse createRecruitmentRequest(CreateRecruitmentRequest request) {
        // Step 1: Reject duplicate requisition codes
        if (recruitmentRequestRepository.existsByRequestCode(request.requestCode())) {
            throw new ConflictException("Recruitment request code already exists: " + request.requestCode());
        }
        // Step 2: Resolve the target department
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        // Step 3: Populate requisition fields and default requestedBy to the signed-in user if blank
        RecruitmentRequest entity = new RecruitmentRequest();
        entity.setRequestCode(request.requestCode());
        entity.setDepartment(department);
        entity.setPositionTitle(request.positionTitle());
        entity.setHeadcount(request.headcount());
        entity.setStatus(RecruitmentStatus.OPEN);
        String requestedBy = (request.requestedBy() != null && !request.requestedBy().isBlank())
                ? request.requestedBy()
                : currentUsername();
        entity.setRequestedBy(requestedBy);

        // Step 4: Persist and map to response DTO
        return toRecruitmentResponse(recruitmentRequestRepository.save(entity));
    }

    /**
     * Lists all recruitment requisitions.
     */
    @Transactional(readOnly = true)
    public List<RecruitmentRequestResponse> listRecruitmentRequests() {
        return recruitmentRequestRepository.findAll().stream()
                .map(this::toRecruitmentResponse)
                .toList();
    }

    /**
     * Adds a candidate to an active recruitment requisition in {@code RESUME_BANK} stage.
     */
    @Transactional
    public CandidateResponse addCandidate(CreateCandidateRequest request) {
        // Step 1: Load the parent recruitment requisition
        RecruitmentRequest recruitmentRequest = recruitmentRequestRepository.findById(request.recruitmentRequestId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Recruitment request not found: " + request.recruitmentRequestId()));

        // Step 2: Disallow adding candidates to a CLOSED requisition
        if (recruitmentRequest.getStatus() == RecruitmentStatus.CLOSED) {
            throw new BusinessRuleException("Cannot add candidates to a closed recruitment request");
        }
        // Step 3: Move an OPEN requisition to IN_PROGRESS as soon as the first candidate enters the pipeline
        if (recruitmentRequest.getStatus() == RecruitmentStatus.OPEN) {
            recruitmentRequest.setStatus(RecruitmentStatus.IN_PROGRESS);
        }

        // Step 4: Create the candidate starting at RESUME_BANK stage and persist
        Candidate candidate = new Candidate();
        candidate.setRecruitmentRequest(recruitmentRequest);
        candidate.setFullName(request.fullName());
        candidate.setEmail(request.email());
        candidate.setPhone(request.phone());
        candidate.setSkills(request.skills());
        candidate.setStage(CandidateStage.RESUME_BANK);

        return toCandidateResponse(candidateRepository.save(candidate));
    }

    /**
     * Lists candidates, optionally filtered by recruitment request ID.
     */
    @Transactional(readOnly = true)
    public List<CandidateResponse> listCandidates(Long requestId) {
        List<Candidate> candidates = (requestId != null)
                ? candidateRepository.findByRecruitmentRequestId(requestId)
                : candidateRepository.findAll();
        return candidates.stream()
                .map(this::toCandidateResponse)
                .toList();
    }

    /**
     * Advances a candidate to a new pipeline stage.
     * When the target stage is {@code JOINED}, automatically creates an {@link Employee} record,
     * links {@code hiredEmployeeId}, and closes the recruitment request if headcount is fulfilled.
     */
    @Transactional
    public CandidateResponse advanceCandidate(Long candidateId, AdvanceCandidateRequest request) {
        // Step 1: Load candidate and block transitions out of terminal stages (JOINED / REJECTED)
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found: " + candidateId));

        if (candidate.getStage() == CandidateStage.JOINED || candidate.getStage() == CandidateStage.REJECTED) {
            throw new BusinessRuleException("Candidate is already in terminal stage: " + candidate.getStage());
        }

        // Step 2: Apply optional offer salary / interview notes and update the candidate's stage
        if (request.offerSalary() != null) {
            candidate.setOfferSalary(request.offerSalary());
        }
        if (request.interviewNotes() != null) {
            candidate.setInterviewNotes(request.interviewNotes());
        }
        candidate.setStage(request.stage());

        // Step 3: On JOINED, auto-onboard the candidate as an Employee and check requisition headcount
        if (request.stage() == CandidateStage.JOINED) {
            Employee hiredEmployee = createEmployeeFromCandidate(candidate);
            candidate.setHiredEmployeeId(hiredEmployee.getId());

            // Close the parent requisition once the number of JOINED candidates meets target headcount
            RecruitmentRequest req = candidate.getRecruitmentRequest();
            long joinedCount = candidateRepository.countByRecruitmentRequestIdAndStage(req.getId(), CandidateStage.JOINED);
            if (joinedCount >= req.getHeadcount()) {
                req.setStatus(RecruitmentStatus.CLOSED);
            }
        }

        // Step 4: Save and return updated candidate details
        return toCandidateResponse(candidateRepository.save(candidate));
    }

    /**
     * Converts a joined {@link Candidate} into an active {@link Employee} in the requisition's department.
     */
    private Employee createEmployeeFromCandidate(Candidate candidate) {
        // Guard against duplicate employee emails
        if (employeeRepository.existsByEmail(candidate.getEmail())) {
            throw new ConflictException("An employee already exists with email: " + candidate.getEmail());
        }

        // Resolve the department from the candidate's recruitment requisition
        RecruitmentRequest req = candidate.getRecruitmentRequest();
        Department department = departmentRepository.findById(req.getDepartment().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + req.getDepartment().getId()));

        // Generate a collision-free employee code derived from the candidate ID
        String employeeCode = generateUniqueEmployeeCode(candidate.getId());

        // Populate and persist the new active Employee record
        Employee employee = new Employee();
        employee.setEmployeeCode(employeeCode);
        employee.setFullName(candidate.getFullName());
        employee.setEmail(candidate.getEmail());
        employee.setDepartment(department);
        employee.setDesignation(req.getPositionTitle());
        employee.setJoiningDate(LocalDate.now());
        employee.setActive(true);

        return employeeRepository.save(employee);
    }

    /**
     * Builds an employee code like {@code EMP-C0001}, appending a timestamp suffix if already taken.
     */
    private String generateUniqueEmployeeCode(Long candidateId) {
        String baseCode = "EMP-C" + String.format("%04d", candidateId);
        if (!employeeRepository.existsByEmployeeCode(baseCode)) {
            return baseCode;
        }
        return baseCode + "-" + (System.currentTimeMillis() % 10000);
    }

    // -------------------------------------------------------------------------
    // Pillar 2: Admin Documents & Support / Accommodation
    // -------------------------------------------------------------------------

    /**
     * Creates a new company or employee-linked document record.
     */
    @Transactional
    public CompanyDocumentResponse createDocument(CreateCompanyDocumentRequest request) {
        // Step 1: Ensure document code is unique
        if (companyDocumentRepository.existsByDocCode(request.docCode())) {
            throw new ConflictException("Document code already exists: " + request.docCode());
        }

        // Step 2: Optionally link the document to a specific employee
        Employee employee = null;
        if (request.employeeId() != null) {
            employee = employeeRepository.findById(request.employeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        }

        // Step 3: Populate metadata, record uploader from SecurityContext, and persist
        CompanyDocument doc = new CompanyDocument();
        doc.setDocCode(request.docCode());
        doc.setTitle(request.title());
        doc.setCategory(request.category());
        doc.setEmployee(employee);
        doc.setReferenceUrl(request.referenceUrl());
        doc.setTransmittedTo(request.transmittedTo());
        doc.setUploadedBy(currentUsername());

        return toDocumentResponse(companyDocumentRepository.save(doc));
    }

    /**
     * Lists documents, optionally filtered by {@link DocumentCategory}.
     */
    @Transactional(readOnly = true)
    public List<CompanyDocumentResponse> listDocuments(DocumentCategory category) {
        List<CompanyDocument> docs = (category != null)
                ? companyDocumentRepository.findByCategory(category)
                : companyDocumentRepository.findAll();
        return docs.stream()
                .map(this::toDocumentResponse)
                .toList();
    }

    /**
     * Submits an employee support or accommodation request in {@code OPEN} status.
     */
    @Transactional
    public SupportResponse createSupportRequest(CreateSupportRequest request) {
        // Step 1: Verify the requesting employee exists
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));

        // Step 2: Create and save the support ticket as OPEN
        SupportAccommodation support = new SupportAccommodation();
        support.setEmployee(employee);
        support.setRequestType(request.requestType());
        support.setDetails(request.details());
        support.setStatus(SupportStatus.OPEN);

        return toSupportResponse(supportAccommodationRepository.save(support));
    }

    /**
     * Lists all support and accommodation requests.
     */
    @Transactional(readOnly = true)
    public List<SupportResponse> listSupportRequests() {
        return supportAccommodationRepository.findAll().stream()
                .map(this::toSupportResponse)
                .toList();
    }

    /**
     * Closes an open support/accommodation request, rejecting if already {@code CLOSED}.
     */
    @Transactional
    public SupportResponse closeSupportRequest(Long id) {
        // Step 1: Load the support ticket
        SupportAccommodation support = supportAccommodationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Support request not found: " + id));

        // Step 2: Prevent double-closing
        if (support.getStatus() == SupportStatus.CLOSED) {
            throw new BusinessRuleException("Support request is already closed");
        }
        // Step 3: Transition status to CLOSED and persist
        support.setStatus(SupportStatus.CLOSED);
        return toSupportResponse(supportAccommodationRepository.save(support));
    }

    // -------------------------------------------------------------------------
    // Pillar 3: Relieve (Offboarding & F&F)
    // -------------------------------------------------------------------------

    /**
     * Initiates offboarding for an active employee and automatically creates 3 department NOCs
     * ({@code HR}, {@code IT & Assets}, and {@code Finance}) in pending state.
     */
    @Transactional
    public RelieveRequestResponse initiateRelieve(CreateRelieveRequest request) {
        // Step 1: Verify the employee exists and is currently active
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));

        if (!employee.isActive()) {
            throw new BusinessRuleException("Employee is already inactive and cannot initiate relieve");
        }
        // Step 2: Prevent duplicate in-flight relieve requests for the same employee
        if (relieveRequestRepository.existsByEmployeeIdAndStatusIn(employee.getId(), ACTIVE_RELIEVE_STATUSES)) {
            throw new ConflictException("An active relieve request already exists for employee: " + employee.getId());
        }

        // Step 3: Create the relieve request starting in NOC_PENDING status
        RelieveRequest relieve = new RelieveRequest();
        relieve.setEmployee(employee);
        relieve.setLastWorkingDate(request.lastWorkingDate());
        relieve.setReason(request.reason());
        relieve.setRemarks(request.remarks());
        relieve.setStatus(RelieveStatus.NOC_PENDING);

        RelieveRequest savedRelieve = relieveRequestRepository.save(relieve);

        // Step 4: Auto-generate the 3 default department NOC checklist items (all initially uncleared)
        for (String deptName : DEFAULT_NOC_DEPARTMENTS) {
            DepartmentNoc noc = new DepartmentNoc();
            noc.setRelieveRequest(savedRelieve);
            noc.setDepartmentName(deptName);
            noc.setCleared(false);
            departmentNocRepository.save(noc);
        }

        return toRelieveResponse(savedRelieve);
    }

    /**
     * Lists all relieve (offboarding) requests.
     */
    @Transactional(readOnly = true)
    public List<RelieveRequestResponse> listRelieveRequests() {
        return relieveRequestRepository.findAll().stream()
                .map(this::toRelieveResponse)
                .toList();
    }

    /**
     * Lists all department NOCs for a given relieve request in creation order.
     */
    @Transactional(readOnly = true)
    public List<DepartmentNocResponse> listNocs(Long relieveRequestId) {
        if (!relieveRequestRepository.existsById(relieveRequestId)) {
            throw new ResourceNotFoundException("Relieve request not found: " + relieveRequestId);
        }
        return departmentNocRepository.findByRelieveRequestIdOrderByIdAsc(relieveRequestId).stream()
                .map(this::toNocResponse)
                .toList();
    }

    /**
     * Clears a single department NOC. Once all NOCs for the parent relieve request are cleared,
     * automatically advances the relieve request status to {@code NOC_CLEARED}.
     */
    @Transactional
    public DepartmentNocResponse clearNoc(Long nocId, ClearNocRequest request) {
        // Step 1: Load the NOC item and guard against clearing an already-cleared NOC
        DepartmentNoc noc = departmentNocRepository.findById(nocId)
                .orElseThrow(() -> new ResourceNotFoundException("Department NOC not found: " + nocId));

        if (noc.isCleared()) {
            throw new BusinessRuleException("Department NOC is already cleared");
        }

        // Step 2: Mark NOC cleared with actor username, optional remarks, and timestamp; flush so the count query sees it
        noc.setCleared(true);
        noc.setClearedBy(currentUsername());
        noc.setRemarks(request != null ? request.remarks() : null);
        noc.setClearedAt(LocalDateTime.now());
        DepartmentNoc savedNoc = departmentNocRepository.saveAndFlush(noc);

        // Step 3: Check if any uncleared NOCs remain; if none, advance parent relieve request to NOC_CLEARED
        RelieveRequest relieveRequest = savedNoc.getRelieveRequest();
        boolean anyPendingNoc = departmentNocRepository.existsByRelieveRequestIdAndClearedFalse(relieveRequest.getId());
        if (!anyPendingNoc) {
            relieveRequest.setStatus(RelieveStatus.NOC_CLEARED);
            relieveRequestRepository.save(relieveRequest);
        }

        return toNocResponse(savedNoc);
    }

    /**
     * Settles Full &amp; Final (F&amp;F) dues for a {@code NOC_CLEARED} relieve request,
     * transitions it to {@code RELIEVED}, and marks the {@link Employee} inactive.
     */
    @Transactional
    public RelieveRequestResponse settleFnf(Long relieveRequestId, SettleFnfRequest request) {
        // Step 1: Load the relieve request and enforce that all NOCs are cleared first
        RelieveRequest relieve = relieveRequestRepository.findById(relieveRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Relieve request not found: " + relieveRequestId));

        if (relieve.getStatus() != RelieveStatus.NOC_CLEARED) {
            throw new BusinessRuleException(
                    "All department NOCs must be cleared before settling F&F. Current status: " + relieve.getStatus());
        }

        // Step 2: Record F&F payout amount and optional settlement remarks
        relieve.setFnfAmount(request.fnfAmount());
        if (request.remarks() != null) {
            relieve.setRemarks(request.remarks());
        }
        // Transition through FNF_SETTLED to RELIEVED and deactivate the employee atomically
        relieve.setStatus(RelieveStatus.FNF_SETTLED);
        relieve.setStatus(RelieveStatus.RELIEVED);

        // Step 3: Mark the employee inactive so they can no longer accrue leave or initiate relieve
        Employee employee = relieve.getEmployee();
        employee.setActive(false);
        employeeRepository.save(employee);

        return toRelieveResponse(relieveRequestRepository.save(relieve));
    }

    // -------------------------------------------------------------------------
    // Helpers & Mappers
    // -------------------------------------------------------------------------

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getName() != null) ? auth.getName() : "system";
    }

    private RecruitmentRequestResponse toRecruitmentResponse(RecruitmentRequest entity) {
        return new RecruitmentRequestResponse(
                entity.getId(),
                entity.getRequestCode(),
                entity.getDepartment().getId(),
                entity.getDepartment().getName(),
                entity.getPositionTitle(),
                entity.getHeadcount(),
                entity.getStatus(),
                entity.getRequestedBy(),
                entity.getCreatedAt()
        );
    }

    private CandidateResponse toCandidateResponse(Candidate entity) {
        return new CandidateResponse(
                entity.getId(),
                entity.getRecruitmentRequest().getId(),
                entity.getRecruitmentRequest().getRequestCode(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getSkills(),
                entity.getStage(),
                entity.getOfferSalary(),
                entity.getInterviewNotes(),
                entity.getHiredEmployeeId(),
                entity.getCreatedAt()
        );
    }

    private CompanyDocumentResponse toDocumentResponse(CompanyDocument entity) {
        Employee emp = entity.getEmployee();
        return new CompanyDocumentResponse(
                entity.getId(),
                entity.getDocCode(),
                entity.getTitle(),
                entity.getCategory(),
                emp != null ? emp.getId() : null,
                emp != null ? emp.getFullName() : null,
                entity.getReferenceUrl(),
                entity.getTransmittedTo(),
                entity.getUploadedBy(),
                entity.getCreatedAt()
        );
    }

    private SupportResponse toSupportResponse(SupportAccommodation entity) {
        return new SupportResponse(
                entity.getId(),
                entity.getEmployee().getId(),
                entity.getEmployee().getFullName(),
                entity.getRequestType(),
                entity.getDetails(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    private RelieveRequestResponse toRelieveResponse(RelieveRequest entity) {
        Employee emp = entity.getEmployee();
        return new RelieveRequestResponse(
                entity.getId(),
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFullName(),
                entity.getLastWorkingDate(),
                entity.getReason(),
                entity.getStatus(),
                entity.getFnfAmount(),
                entity.getRemarks(),
                entity.getCreatedAt()
        );
    }

    private DepartmentNocResponse toNocResponse(DepartmentNoc entity) {
        return new DepartmentNocResponse(
                entity.getId(),
                entity.getRelieveRequest().getId(),
                entity.getDepartmentName(),
                entity.isCleared(),
                entity.getClearedBy(),
                entity.getRemarks(),
                entity.getClearedAt()
        );
    }
}
