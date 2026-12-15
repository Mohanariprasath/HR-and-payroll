package com.tactive.erp.leave.controller;

import com.tactive.erp.common.PageResponse;
import com.tactive.erp.leave.dto.AllocateLeaveBalanceRequest;
import com.tactive.erp.leave.dto.CreateHolidayRequest;
import com.tactive.erp.leave.dto.CreateLeaveTypeRequest;
import com.tactive.erp.leave.dto.DecideLeaveRequest;
import com.tactive.erp.leave.dto.HolidayResponse;
import com.tactive.erp.leave.dto.LeaveAccrualResult;
import com.tactive.erp.leave.dto.LeaveBalanceResponse;
import com.tactive.erp.leave.dto.LeaveRequestResponse;
import com.tactive.erp.leave.dto.LeaveTypeResponse;
import com.tactive.erp.leave.dto.SubmitLeaveRequest;
import com.tactive.erp.leave.entity.LeaveStatus;
import com.tactive.erp.leave.service.LeavePipelineService;
import com.tactive.erp.leave.service.LeaveService;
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

@RestController
@RequestMapping("/api/v1/leave")
public class LeaveController {

    private final LeaveService leaveService;
    private final LeavePipelineService leavePipelineService;

    public LeaveController(LeaveService leaveService, LeavePipelineService leavePipelineService) {
        this.leaveService = leaveService;
        this.leavePipelineService = leavePipelineService;
    }

    @PostMapping("/types")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public LeaveTypeResponse createLeaveType(@Valid @RequestBody CreateLeaveTypeRequest request) {
        return leaveService.createLeaveType(request);
    }

    @GetMapping("/types")
    @PreAuthorize("isAuthenticated()")
    public List<LeaveTypeResponse> listLeaveTypes() {
        return leaveService.listLeaveTypes();
    }

    @PostMapping("/holidays")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public HolidayResponse createHoliday(@Valid @RequestBody CreateHolidayRequest request) {
        return leaveService.createHoliday(request);
    }

    @GetMapping("/holidays")
    @PreAuthorize("isAuthenticated()")
    public List<HolidayResponse> listHolidays() {
        return leaveService.listHolidays();
    }

    @PostMapping("/balances/allocate")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public LeaveBalanceResponse allocateBalance(@Valid @RequestBody AllocateLeaveBalanceRequest request) {
        return leaveService.allocateBalance(request);
    }

    @GetMapping("/balances")
    @PreAuthorize("isAuthenticated()")
    public List<LeaveBalanceResponse> listBalances(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Integer year
    ) {
        return leaveService.listBalances(employeeId, year);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse submitLeaveRequest(@Valid @RequestBody SubmitLeaveRequest request) {
        return leaveService.submitLeaveRequest(request);
    }

    @GetMapping("/requests")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<LeaveRequestResponse> listLeaveRequests(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) LeaveStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return leaveService.listLeaveRequests(employeeId, status, pageable);
    }

    @PostMapping("/requests/{id}/decide")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN', 'MANAGER')")
    public LeaveRequestResponse decideLeaveRequest(
            @PathVariable Long id,
            @Valid @RequestBody DecideLeaveRequest request,
            Authentication authentication
    ) {
        String approverEmail = authentication != null ? authentication.getName() : "system";
        return leaveService.decideLeaveRequest(id, request, approverEmail);
    }

    @PostMapping("/requests/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse cancelLeaveRequest(@PathVariable Long id) {
        return leaveService.cancelLeaveRequest(id);
    }

    @PostMapping("/pipeline/accrue")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public LeaveAccrualResult accrueBalances(@RequestParam(required = false) Integer year) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        return leavePipelineService.accrueAnnualBalances(targetYear);
    }
}
