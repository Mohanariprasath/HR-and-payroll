package com.tactive.erp.hrlifecycle.controller;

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
import com.tactive.erp.hrlifecycle.entity.DocumentCategory;
import com.tactive.erp.hrlifecycle.service.HrLifecycleService;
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

    @PostMapping("/recruitment/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public RecruitmentRequestResponse createRecruitmentRequest(
            @Valid @RequestBody CreateRecruitmentRequest request) {
        return hrLifecycleService.createRecruitmentRequest(request);
    }

    @GetMapping("/recruitment/requests")
    @PreAuthorize("isAuthenticated()")
    public List<RecruitmentRequestResponse> listRecruitmentRequests() {
        return hrLifecycleService.listRecruitmentRequests();
    }

    @PostMapping("/recruitment/candidates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public CandidateResponse addCandidate(@Valid @RequestBody CreateCandidateRequest request) {
        return hrLifecycleService.addCandidate(request);
    }

    @GetMapping("/recruitment/candidates")
    @PreAuthorize("isAuthenticated()")
    public List<CandidateResponse> listCandidates(@RequestParam(required = false) Long requestId) {
        return hrLifecycleService.listCandidates(requestId);
    }

    @PostMapping("/recruitment/candidates/{id}/advance")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public CandidateResponse advanceCandidate(
            @PathVariable Long id,
            @Valid @RequestBody AdvanceCandidateRequest request) {
        return hrLifecycleService.advanceCandidate(id, request);
    }

    // -------------------------------------------------------------------------
    // Admin Documents & Support / Accommodation
    // -------------------------------------------------------------------------

    @PostMapping("/admin/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public CompanyDocumentResponse createDocument(@Valid @RequestBody CreateCompanyDocumentRequest request) {
        return hrLifecycleService.createDocument(request);
    }

    @GetMapping("/admin/documents")
    @PreAuthorize("isAuthenticated()")
    public List<CompanyDocumentResponse> listDocuments(
            @RequestParam(required = false) DocumentCategory category) {
        return hrLifecycleService.listDocuments(category);
    }

    @PostMapping("/admin/support")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public SupportResponse createSupportRequest(@Valid @RequestBody CreateSupportRequest request) {
        return hrLifecycleService.createSupportRequest(request);
    }

    @GetMapping("/admin/support")
    @PreAuthorize("isAuthenticated()")
    public List<SupportResponse> listSupportRequests() {
        return hrLifecycleService.listSupportRequests();
    }

    @PostMapping("/admin/support/{id}/close")
    @PreAuthorize("isAuthenticated()")
    public SupportResponse closeSupportRequest(@PathVariable Long id) {
        return hrLifecycleService.closeSupportRequest(id);
    }

    // -------------------------------------------------------------------------
    // Relieve (Offboarding & F&F)
    // -------------------------------------------------------------------------

    @PostMapping("/relieve/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public RelieveRequestResponse initiateRelieve(@Valid @RequestBody CreateRelieveRequest request) {
        return hrLifecycleService.initiateRelieve(request);
    }

    @GetMapping("/relieve/requests")
    @PreAuthorize("isAuthenticated()")
    public List<RelieveRequestResponse> listRelieveRequests() {
        return hrLifecycleService.listRelieveRequests();
    }

    @GetMapping("/relieve/requests/{id}/nocs")
    @PreAuthorize("isAuthenticated()")
    public List<DepartmentNocResponse> listNocs(@PathVariable Long id) {
        return hrLifecycleService.listNocs(id);
    }

    @PostMapping("/relieve/nocs/{nocId}/clear")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN', 'MANAGER', 'FINANCE_OFFICER')")
    public DepartmentNocResponse clearNoc(
            @PathVariable Long nocId,
            @Valid @RequestBody(required = false) ClearNocRequest request) {
        return hrLifecycleService.clearNoc(nocId, request);
    }

    @PostMapping("/relieve/requests/{id}/settle-fnf")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public RelieveRequestResponse settleFnf(
            @PathVariable Long id,
            @Valid @RequestBody SettleFnfRequest request) {
        return hrLifecycleService.settleFnf(id, request);
    }
}
