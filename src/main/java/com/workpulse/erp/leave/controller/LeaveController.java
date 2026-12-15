package com.workpulse.erp.leave.controller;

import com.workpulse.erp.common.PageResponse;
import com.workpulse.erp.leave.dto.AllocateLeaveBalanceRequest;
import com.workpulse.erp.leave.dto.CreateHolidayRequest;
import com.workpulse.erp.leave.dto.CreateLeaveTypeRequest;
import com.workpulse.erp.leave.dto.DecideLeaveRequest;
import com.workpulse.erp.leave.dto.HolidayResponse;
import com.workpulse.erp.leave.dto.LeaveAccrualResult;
import com.workpulse.erp.leave.dto.LeaveBalanceResponse;
import com.workpulse.erp.leave.dto.LeaveRequestResponse;
import com.workpulse.erp.leave.dto.LeaveTypeResponse;
import com.workpulse.erp.leave.dto.SubmitLeaveRequest;
import com.workpulse.erp.leave.entity.LeaveStatus;
import com.workpulse.erp.leave.service.LeavePipelineService;
import com.workpulse.erp.leave.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller exposing leave management endpoints under {@code /api/v1/leave}.
 * <p>
 * Provides operations for leave types, company holidays, balance allocation/accrual,
 * leave request submission, manager/HR approval or rejection, and cancellation.
 */
@RestController
@RequestMapping("/api/v1/leave")
public class LeaveController {

    private final LeaveService leaveService;
    private final LeavePipelineService leavePipelineService;

    public LeaveController(LeaveService leaveService, LeavePipelineService leavePipelineService) {
        this.leaveService = leaveService;
        this.leavePipelineService = leavePipelineService;
    }

    /**
     * Creates a new leave type (e.g., ANNUAL, SICK) with a normalized uppercase code.
     */
    @PostMapping("/types")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public LeaveTypeResponse createLeaveType(@Valid @RequestBody CreateLeaveTypeRequest request) {
        // Validate unique code and persist active leave type
        return leaveService.createLeaveType(request);
    }

    /**
     * Lists all configured leave types.
     */
    @GetMapping("/types")
    @PreAuthorize("isAuthenticated()")
    public List<LeaveTypeResponse> listLeaveTypes() {
        // Fetch and return all leave types
        return leaveService.listLeaveTypes();
    }

    /**
     * Registers a company holiday date used to exclude non-working days from leave counts.
     */
    @PostMapping("/holidays")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public HolidayResponse createHoliday(@Valid @RequestBody CreateHolidayRequest request) {
        // Ensure no duplicate holiday exists on the given date and save it
        return leaveService.createHoliday(request);
    }

    /**
     * Lists all configured company holidays.
     */
    @GetMapping("/holidays")
    @PreAuthorize("isAuthenticated()")
    public List<HolidayResponse> listHolidays() {
        // Return all holidays in the calendar
        return leaveService.listHolidays();
    }

    /**
     * Allocates or tops up leave days for an employee, leave type, and calendar year.
     */
    @PostMapping("/balances/allocate")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public LeaveBalanceResponse allocateBalance(@Valid @RequestBody AllocateLeaveBalanceRequest request) {
        // Add requested days to existing balance (or initialize a new balance row)
        return leaveService.allocateBalance(request);
    }

    /**
     * Lists leave balances with optional filtering by employee ID and/or year.
     */
    @GetMapping("/balances")
    @PreAuthorize("isAuthenticated()")
    public List<LeaveBalanceResponse> listBalances(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Integer year
    ) {
        // Query balances matching the provided filter combination
        return leaveService.listBalances(employeeId, year);
    }

    /**
     * Submits a new leave request after checking date validity, overlaps, business days, and balance.
     */
    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse submitLeaveRequest(@Valid @RequestBody SubmitLeaveRequest request) {
        // Compute working days (excluding weekends/holidays) and save as PENDING
        return leaveService.submitLeaveRequest(request);
    }

    /**
     * Returns a paginated list of leave requests, optionally filtered by employee ID and/or status.
     */
    @GetMapping("/requests")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<LeaveRequestResponse> listLeaveRequests(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) LeaveStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        // Delegate filtered pagination query to the service
        return leaveService.listLeaveRequests(employeeId, status, pageable);
    }

    /**
     * Approves or rejects a PENDING leave request; deducts balance atomically on approval.
     */
    @PostMapping("/requests/{id}/decide")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN', 'MANAGER')")
    public LeaveRequestResponse decideLeaveRequest(
            @PathVariable Long id,
            @Valid @RequestBody DecideLeaveRequest request,
            Authentication authentication
    ) {
        // Extract the acting approver's email from the security context (fallback to "system")
        String approverEmail = authentication != null ? authentication.getName() : "system";
        // Record the approval step and update request status + balance if approved
        return leaveService.decideLeaveRequest(id, request, approverEmail);
    }

    /**
     * Cancels a PENDING or APPROVED leave request, restoring deducted balance if it was approved.
     */
    @PostMapping("/requests/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse cancelLeaveRequest(@PathVariable Long id) {
        // Cancel the request and credit back used days when cancelling an approved leave
        return leaveService.cancelLeaveRequest(id);
    }

    /**
     * Triggers annual leave balance accrual for all active employees and active leave types.
     */
    @PostMapping("/pipeline/accrue")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public LeaveAccrualResult accrueBalances(@RequestParam(required = false) Integer year) {
        // Default to the current calendar year when no explicit year parameter is supplied
        int targetYear = year != null ? year : LocalDate.now().getYear();
        // Idempotently initialize missing balances for the target year
        return leavePipelineService.accrueAnnualBalances(targetYear);
    }
}
