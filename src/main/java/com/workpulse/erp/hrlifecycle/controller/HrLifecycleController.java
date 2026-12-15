package com.workpulse.erp.hrlifecycle.controller;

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
import com.workpulse.erp.hrlifecycle.entity.DocumentCategory;
import com.workpulse.erp.hrlifecycle.service.HrLifecycleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing endpoints for the HR Lifecycle module under {@code /api/v1/hr-lifecycle}.
 * <p>
 * Covers three pillars:
 * 1. Recruitment (job requests, candidates, and stage progression to hire).
 * 2. Admin Documents & Support/Accommodation requests.
 * 3. Relieve / Offboarding (initiating exit, clearing department NOCs, and F&F settlement).
 */
@RestController
@RequestMapping("/api/v1/hr-lifecycle")
public class HrLifecycleController {

    private final HrLifecycleService hrLifecycleService;

    public HrLifecycleController(HrLifecycleService hrLifecycleService) {
        this.hrLifecycleService = hrLifecycleService;
    }

    // -------------------------------------------------------------------------
    // Recruitment
    // -------------------------------------------------------------------------

    /**
     * Opens a new recruitment requisition for a department and target headcount.
     */
    @PostMapping("/recruitment/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public RecruitmentRequestResponse createRecruitmentRequest(
            @Valid @RequestBody CreateRecruitmentRequest request) {
        // Delegate validation, default requester resolution, and persistence to the service
        return hrLifecycleService.createRecruitmentRequest(request);
    }

    /**
     * Lists all recruitment requests across departments.
     */
    @GetMapping("/recruitment/requests")
    @PreAuthorize("isAuthenticated()")
    public List<RecruitmentRequestResponse> listRecruitmentRequests() {
        // Return all recruitment requests mapped to response DTOs
        return hrLifecycleService.listRecruitmentRequests();
    }

    /**
     * Adds a new candidate to an open or in-progress recruitment request.
     */
    @PostMapping("/recruitment/candidates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public CandidateResponse addCandidate(@Valid @RequestBody CreateCandidateRequest request) {
        // Register the candidate in RESUME_BANK stage and transition OPEN request to IN_PROGRESS
        return hrLifecycleService.addCandidate(request);
    }

    /**
     * Lists candidates, optionally filtered by recruitment request ID.
     */
    @GetMapping("/recruitment/candidates")
    @PreAuthorize("isAuthenticated()")
    public List<CandidateResponse> listCandidates(@RequestParam(required = false) Long requestId) {
        // Filter by requestId when provided; otherwise return all candidates
        return hrLifecycleService.listCandidates(requestId);
    }

    /**
     * Advances a candidate to a new pipeline stage; auto-creates an Employee if stage is JOINED.
     */
    @PostMapping("/recruitment/candidates/{id}/advance")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public CandidateResponse advanceCandidate(
            @PathVariable Long id,
            @Valid @RequestBody AdvanceCandidateRequest request) {
        // Update stage/notes/offer and trigger onboarding + headcount closure check on JOINED
        return hrLifecycleService.advanceCandidate(id, request);
    }

    // -------------------------------------------------------------------------
    // Admin Documents & Support / Accommodation
    // -------------------------------------------------------------------------

    /**
     * Registers a company or employee-specific document record.
     */
    @PostMapping("/admin/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public CompanyDocumentResponse createDocument(@Valid @RequestBody CreateCompanyDocumentRequest request) {
        // Validate unique docCode, link optional employee, and record uploader from security context
        return hrLifecycleService.createDocument(request);
    }

    /**
     * Lists admin documents, optionally filtered by document category.
     */
    @GetMapping("/admin/documents")
    @PreAuthorize("isAuthenticated()")
    public List<CompanyDocumentResponse> listDocuments(
            @RequestParam(required = false) DocumentCategory category) {
        // Return category-filtered documents or all documents if category is omitted
        return hrLifecycleService.listDocuments(category);
    }

    /**
     * Submits a new employee support or accommodation request in OPEN status.
     */
    @PostMapping("/admin/support")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public SupportResponse createSupportRequest(@Valid @RequestBody CreateSupportRequest request) {
        // Verify employee exists and persist the new support request
        return hrLifecycleService.createSupportRequest(request);
    }

    /**
     * Lists all employee support and accommodation requests.
     */
    @GetMapping("/admin/support")
    @PreAuthorize("isAuthenticated()")
    public List<SupportResponse> listSupportRequests() {
        // Fetch and map all support requests
        return hrLifecycleService.listSupportRequests();
    }

    /**
     * Marks an open support/accommodation request as CLOSED.
     */
    @PostMapping("/admin/support/{id}/close")
    @PreAuthorize("isAuthenticated()")
    public SupportResponse closeSupportRequest(@PathVariable Long id) {
        // Transition support request from OPEN to CLOSED (rejects if already closed)
        return hrLifecycleService.closeSupportRequest(id);
    }

    // -------------------------------------------------------------------------
    // Relieve (Offboarding & F&F)
    // -------------------------------------------------------------------------

    /**
     * Initiates employee offboarding and automatically creates 3 department NOC records.
     */
    @PostMapping("/relieve/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public RelieveRequestResponse initiateRelieve(@Valid @RequestBody CreateRelieveRequest request) {
        // Create the relieve request in NOC_PENDING status along with HR, IT & Assets, and Finance NOCs
        return hrLifecycleService.initiateRelieve(request);
    }

    /**
     * Lists all employee relieve (offboarding) requests.
     */
    @GetMapping("/relieve/requests")
    @PreAuthorize("isAuthenticated()")
    public List<RelieveRequestResponse> listRelieveRequests() {
        // Return all offboarding requests mapped to response DTOs
        return hrLifecycleService.listRelieveRequests();
    }

    /**
     * Lists all department NOC items associated with a specific relieve request.
     */
    @GetMapping("/relieve/requests/{id}/nocs")
    @PreAuthorize("isAuthenticated()")
    public List<DepartmentNocResponse> listNocs(@PathVariable Long id) {
        // Verify relieve request exists and return its ordered NOC checklist
        return hrLifecycleService.listNocs(id);
    }

    /**
     * Clears a single department NOC; marks the parent relieve request NOC_CLEARED once all are cleared.
     */
    @PostMapping("/relieve/nocs/{nocId}/clear")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN', 'MANAGER', 'FINANCE_OFFICER')")
    public DepartmentNocResponse clearNoc(
            @PathVariable Long nocId,
            @Valid @RequestBody(required = false) ClearNocRequest request) {
        // Record clearing user/timestamp and auto-advance parent relieve status if no pending NOCs remain
        return hrLifecycleService.clearNoc(nocId, request);
    }

    /**
     * Settles Full & Final (F&F) dues and marks the employee inactive once all NOCs are cleared.
     */
    @PostMapping("/relieve/requests/{id}/settle-fnf")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public RelieveRequestResponse settleFnf(
            @PathVariable Long id,
            @Valid @RequestBody SettleFnfRequest request) {
        // Record F&F amount, mark request RELIEVED, and deactivate the employee atomically
        return hrLifecycleService.settleFnf(id, request);
    }
}
