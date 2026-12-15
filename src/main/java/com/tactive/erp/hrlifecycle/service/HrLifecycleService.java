package com.tactive.erp.hrlifecycle.service;

import com.tactive.erp.common.exception.BusinessRuleException;
import com.tactive.erp.common.exception.ConflictException;
import com.tactive.erp.common.exception.ResourceNotFoundException;
import com.tactive.erp.hr.entity.Department;
import com.tactive.erp.hr.entity.Employee;
import com.tactive.erp.hr.repository.DepartmentRepository;
import com.tactive.erp.hr.repository.EmployeeRepository;
import com.tactive.erp.hrlifecycle.dto.AdvanceCandidateRequest;
import com.tactive.erp.hrlifecycle.dto.CandidateResponse;
import com.tactive.erp.hrlifecycle.dto.ClearNocRequest;
import com.tactive.erp.hrlifecycle.dto.CompanyDocumentResponse;
import com.tactive.erp.hrlifecycle.dto.CreateCandidateRequest;
import com.tactive.erp.hrlifecycle.dto.CreateCompanyDocumentRequest;
import com.tactive.erp.hrlifecycle.dto.CreateRecruitmentRequest;
import com.tactive.erp.hrlifecycle.dto.CreateRelieveRequest;
import com.tactive.erp.hrlifecycle.dto.CreateSupportRequest;
import com.tactive.erp.hrlifecycle.dto.DepartmentNocResponse;
import com.tactive.erp.hrlifecycle.dto.RecruitmentRequestResponse;
import com.tactive.erp.hrlifecycle.dto.RelieveRequestResponse;
import com.tactive.erp.hrlifecycle.dto.SettleFnfRequest;
import com.tactive.erp.hrlifecycle.dto.SupportResponse;
import com.tactive.erp.hrlifecycle.entity.Candidate;
import com.tactive.erp.hrlifecycle.entity.CandidateStage;
import com.tactive.erp.hrlifecycle.entity.CompanyDocument;
import com.tactive.erp.hrlifecycle.entity.DepartmentNoc;
import com.tactive.erp.hrlifecycle.entity.DocumentCategory;
import com.tactive.erp.hrlifecycle.entity.RecruitmentRequest;
import com.tactive.erp.hrlifecycle.entity.RecruitmentStatus;
import com.tactive.erp.hrlifecycle.entity.RelieveRequest;
import com.tactive.erp.hrlifecycle.entity.RelieveStatus;
import com.tactive.erp.hrlifecycle.entity.SupportAccommodation;
import com.tactive.erp.hrlifecycle.entity.SupportStatus;
import com.tactive.erp.hrlifecycle.repository.CandidateRepository;
import com.tactive.erp.hrlifecycle.repository.CompanyDocumentRepository;
import com.tactive.erp.hrlifecycle.repository.DepartmentNocRepository;
import com.tactive.erp.hrlifecycle.repository.RecruitmentRequestRepository;
import com.tactive.erp.hrlifecycle.repository.RelieveRequestRepository;
import com.tactive.erp.hrlifecycle.repository.SupportAccommodationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class HrLifecycleService {

    private static final List<String> DEFAULT_NOC_DEPARTMENTS = List.of("HR", "IT & Assets", "Finance");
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

    @Transactional
    public RecruitmentRequestResponse createRecruitmentRequest(CreateRecruitmentRequest request) {
        if (recruitmentRequestRepository.existsByRequestCode(request.requestCode())) {
            throw new ConflictException("Recruitment request code already exists: " + request.requestCode());
        }
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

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

        return toRecruitmentResponse(recruitmentRequestRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<RecruitmentRequestResponse> listRecruitmentRequests() {
        return recruitmentRequestRepository.findAll().stream()
                .map(this::toRecruitmentResponse)
                .toList();
    }

    @Transactional
    public CandidateResponse addCandidate(CreateCandidateRequest request) {
        RecruitmentRequest recruitmentRequest = recruitmentRequestRepository.findById(request.recruitmentRequestId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Recruitment request not found: " + request.recruitmentRequestId()));

        if (recruitmentRequest.getStatus() == RecruitmentStatus.CLOSED) {
            throw new BusinessRuleException("Cannot add candidates to a closed recruitment request");
        }
        if (recruitmentRequest.getStatus() == RecruitmentStatus.OPEN) {
            recruitmentRequest.setStatus(RecruitmentStatus.IN_PROGRESS);
        }

        Candidate candidate = new Candidate();
        candidate.setRecruitmentRequest(recruitmentRequest);
        candidate.setFullName(request.fullName());
        candidate.setEmail(request.email());
        candidate.setPhone(request.phone());
        candidate.setSkills(request.skills());
        candidate.setStage(CandidateStage.RESUME_BANK);

        return toCandidateResponse(candidateRepository.save(candidate));
    }

    @Transactional(readOnly = true)
    public List<CandidateResponse> listCandidates(Long requestId) {
        List<Candidate> candidates = (requestId != null)
                ? candidateRepository.findByRecruitmentRequestId(requestId)
                : candidateRepository.findAll();
        return candidates.stream()
                .map(this::toCandidateResponse)
                .toList();
    }

    @Transactional
    public CandidateResponse advanceCandidate(Long candidateId, AdvanceCandidateRequest request) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found: " + candidateId));

        if (candidate.getStage() == CandidateStage.JOINED || candidate.getStage() == CandidateStage.REJECTED) {
            throw new BusinessRuleException("Candidate is already in terminal stage: " + candidate.getStage());
        }

        if (request.offerSalary() != null) {
            candidate.setOfferSalary(request.offerSalary());
        }
        if (request.interviewNotes() != null) {
            candidate.setInterviewNotes(request.interviewNotes());
        }
        candidate.setStage(request.stage());

        if (request.stage() == CandidateStage.JOINED) {
            Employee hiredEmployee = createEmployeeFromCandidate(candidate);
            candidate.setHiredEmployeeId(hiredEmployee.getId());

            RecruitmentRequest req = candidate.getRecruitmentRequest();
            long joinedCount = candidateRepository.countByRecruitmentRequestIdAndStage(req.getId(), CandidateStage.JOINED);
            if (joinedCount >= req.getHeadcount()) {
                req.setStatus(RecruitmentStatus.CLOSED);
            }
        }

        return toCandidateResponse(candidateRepository.save(candidate));
    }

    private Employee createEmployeeFromCandidate(Candidate candidate) {
        if (employeeRepository.existsByEmail(candidate.getEmail())) {
            throw new ConflictException("An employee already exists with email: " + candidate.getEmail());
        }

        RecruitmentRequest req = candidate.getRecruitmentRequest();
        Department department = departmentRepository.findById(req.getDepartment().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + req.getDepartment().getId()));

        String employeeCode = generateUniqueEmployeeCode(candidate.getId());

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

    @Transactional
    public CompanyDocumentResponse createDocument(CreateCompanyDocumentRequest request) {
        if (companyDocumentRepository.existsByDocCode(request.docCode())) {
            throw new ConflictException("Document code already exists: " + request.docCode());
        }

        Employee employee = null;
        if (request.employeeId() != null) {
            employee = employeeRepository.findById(request.employeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        }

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

    @Transactional(readOnly = true)
    public List<CompanyDocumentResponse> listDocuments(DocumentCategory category) {
        List<CompanyDocument> docs = (category != null)
                ? companyDocumentRepository.findByCategory(category)
                : companyDocumentRepository.findAll();
        return docs.stream()
                .map(this::toDocumentResponse)
                .toList();
    }

    @Transactional
    public SupportResponse createSupportRequest(CreateSupportRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));

        SupportAccommodation support = new SupportAccommodation();
        support.setEmployee(employee);
        support.setRequestType(request.requestType());
        support.setDetails(request.details());
        support.setStatus(SupportStatus.OPEN);

        return toSupportResponse(supportAccommodationRepository.save(support));
    }

    @Transactional(readOnly = true)
    public List<SupportResponse> listSupportRequests() {
        return supportAccommodationRepository.findAll().stream()
                .map(this::toSupportResponse)
                .toList();
    }

    @Transactional
    public SupportResponse closeSupportRequest(Long id) {
        SupportAccommodation support = supportAccommodationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Support request not found: " + id));

        if (support.getStatus() == SupportStatus.CLOSED) {
            throw new BusinessRuleException("Support request is already closed");
        }
        support.setStatus(SupportStatus.CLOSED);
        return toSupportResponse(supportAccommodationRepository.save(support));
    }

    // -------------------------------------------------------------------------
    // Pillar 3: Relieve (Offboarding & F&F)
    // -------------------------------------------------------------------------

    @Transactional
    public RelieveRequestResponse initiateRelieve(CreateRelieveRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));

        if (!employee.isActive()) {
            throw new BusinessRuleException("Employee is already inactive and cannot initiate relieve");
        }
        if (relieveRequestRepository.existsByEmployeeIdAndStatusIn(employee.getId(), ACTIVE_RELIEVE_STATUSES)) {
            throw new ConflictException("An active relieve request already exists for employee: " + employee.getId());
        }

        RelieveRequest relieve = new RelieveRequest();
        relieve.setEmployee(employee);
        relieve.setLastWorkingDate(request.lastWorkingDate());
        relieve.setReason(request.reason());
        relieve.setRemarks(request.remarks());
        relieve.setStatus(RelieveStatus.NOC_PENDING);

        RelieveRequest savedRelieve = relieveRequestRepository.save(relieve);

        for (String deptName : DEFAULT_NOC_DEPARTMENTS) {
            DepartmentNoc noc = new DepartmentNoc();
            noc.setRelieveRequest(savedRelieve);
            noc.setDepartmentName(deptName);
            noc.setCleared(false);
            departmentNocRepository.save(noc);
        }

        return toRelieveResponse(savedRelieve);
    }

    @Transactional(readOnly = true)
    public List<RelieveRequestResponse> listRelieveRequests() {
        return relieveRequestRepository.findAll().stream()
                .map(this::toRelieveResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentNocResponse> listNocs(Long relieveRequestId) {
        if (!relieveRequestRepository.existsById(relieveRequestId)) {
            throw new ResourceNotFoundException("Relieve request not found: " + relieveRequestId);
        }
        return departmentNocRepository.findByRelieveRequestIdOrderByIdAsc(relieveRequestId).stream()
                .map(this::toNocResponse)
                .toList();
    }

    @Transactional
    public DepartmentNocResponse clearNoc(Long nocId, ClearNocRequest request) {
        DepartmentNoc noc = departmentNocRepository.findById(nocId)
                .orElseThrow(() -> new ResourceNotFoundException("Department NOC not found: " + nocId));

        if (noc.isCleared()) {
            throw new BusinessRuleException("Department NOC is already cleared");
        }

        noc.setCleared(true);
        noc.setClearedBy(currentUsername());
        noc.setRemarks(request != null ? request.remarks() : null);
        noc.setClearedAt(LocalDateTime.now());
        DepartmentNoc savedNoc = departmentNocRepository.saveAndFlush(noc);

        RelieveRequest relieveRequest = savedNoc.getRelieveRequest();
        boolean anyPendingNoc = departmentNocRepository.existsByRelieveRequestIdAndClearedFalse(relieveRequest.getId());
        if (!anyPendingNoc) {
            relieveRequest.setStatus(RelieveStatus.NOC_CLEARED);
            relieveRequestRepository.save(relieveRequest);
        }

        return toNocResponse(savedNoc);
    }

    @Transactional
    public RelieveRequestResponse settleFnf(Long relieveRequestId, SettleFnfRequest request) {
        RelieveRequest relieve = relieveRequestRepository.findById(relieveRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Relieve request not found: " + relieveRequestId));

        if (relieve.getStatus() != RelieveStatus.NOC_CLEARED) {
            throw new BusinessRuleException(
                    "All department NOCs must be cleared before settling F&F. Current status: " + relieve.getStatus());
        }

        relieve.setFnfAmount(request.fnfAmount());
        if (request.remarks() != null) {
            relieve.setRemarks(request.remarks());
        }
        // Transition through FNF_SETTLED to RELIEVED and deactivate the employee atomically
        relieve.setStatus(RelieveStatus.FNF_SETTLED);
        relieve.setStatus(RelieveStatus.RELIEVED);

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
