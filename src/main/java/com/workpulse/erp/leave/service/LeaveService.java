package com.workpulse.erp.leave.service;

import com.workpulse.erp.common.PageResponse;
import com.workpulse.erp.common.exception.BusinessRuleException;
import com.workpulse.erp.common.exception.ConflictException;
import com.workpulse.erp.common.exception.ResourceNotFoundException;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import com.workpulse.erp.leave.dto.AllocateLeaveBalanceRequest;
import com.workpulse.erp.leave.dto.CreateHolidayRequest;
import com.workpulse.erp.leave.dto.CreateLeaveTypeRequest;
import com.workpulse.erp.leave.dto.DecideLeaveRequest;
import com.workpulse.erp.leave.dto.HolidayResponse;
import com.workpulse.erp.leave.dto.LeaveBalanceResponse;
import com.workpulse.erp.leave.dto.LeaveRequestResponse;
import com.workpulse.erp.leave.dto.LeaveTypeResponse;
import com.workpulse.erp.leave.dto.SubmitLeaveRequest;
import com.workpulse.erp.leave.entity.ApprovalDecision;
import com.workpulse.erp.leave.entity.ApprovalStep;
import com.workpulse.erp.leave.entity.HolidayCalendar;
import com.workpulse.erp.leave.entity.LeaveBalance;
import com.workpulse.erp.leave.entity.LeaveRequest;
import com.workpulse.erp.leave.entity.LeaveStatus;
import com.workpulse.erp.leave.entity.LeaveType;
import com.workpulse.erp.leave.repository.ApprovalStepRepository;
import com.workpulse.erp.leave.repository.HolidayCalendarRepository;
import com.workpulse.erp.leave.repository.LeaveBalanceRepository;
import com.workpulse.erp.leave.repository.LeaveRequestRepository;
import com.workpulse.erp.leave.repository.LeaveTypeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Core service for leave management: leave types, holiday calendar, balance allocation,
 * leave request submission (with overlap detection and business-day calculation),
 * approval/rejection with atomic balance deduction, and cancellation with balance restoration.
 */
@Service
public class LeaveService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final HolidayCalendarRepository holidayCalendarRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final ApprovalStepRepository approvalStepRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveService(
            LeaveTypeRepository leaveTypeRepository,
            HolidayCalendarRepository holidayCalendarRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            ApprovalStepRepository approvalStepRepository,
            EmployeeRepository employeeRepository
    ) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.holidayCalendarRepository = holidayCalendarRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.approvalStepRepository = approvalStepRepository;
        this.employeeRepository = employeeRepository;
    }

    /**
     * Creates a new active leave type after normalizing and verifying uniqueness of its code.
     */
    @Transactional
    public LeaveTypeResponse createLeaveType(CreateLeaveTypeRequest request) {
        // Normalize code to trimmed uppercase so duplicates like "al" and "AL" are caught
        String normalizedCode = request.code().trim().toUpperCase();
        if (leaveTypeRepository.existsByCode(normalizedCode)) {
            throw new ConflictException("Leave type with code " + normalizedCode + " already exists");
        }

        // Build and persist the new leave type as active by default
        LeaveType leaveType = new LeaveType();
        leaveType.setCode(normalizedCode);
        leaveType.setName(request.name().trim());
        leaveType.setAnnualAllowance(request.annualAllowance());
        leaveType.setPaid(request.paid());
        leaveType.setActive(true);

        return LeaveTypeResponse.from(leaveTypeRepository.save(leaveType));
    }

    /**
     * Returns all configured leave types.
     */
    @Transactional(readOnly = true)
    public List<LeaveTypeResponse> listLeaveTypes() {
        return leaveTypeRepository.findAll().stream()
                .map(LeaveTypeResponse::from)
                .toList();
    }

    /**
     * Registers a company holiday on a specific date, rejecting duplicate dates.
     */
    @Transactional
    public HolidayResponse createHoliday(CreateHolidayRequest request) {
        // Prevent multiple holiday entries on the same calendar date
        if (holidayCalendarRepository.existsByHolidayDate(request.holidayDate())) {
            throw new ConflictException("Holiday already exists on " + request.holidayDate());
        }

        // Persist the holiday entry with a trimmed display name
        HolidayCalendar holiday = new HolidayCalendar();
        holiday.setHolidayDate(request.holidayDate());
        holiday.setName(request.name().trim());

        return HolidayResponse.from(holidayCalendarRepository.save(holiday));
    }

    /**
     * Returns all holidays in the company holiday calendar.
     */
    @Transactional(readOnly = true)
    public List<HolidayResponse> listHolidays() {
        return holidayCalendarRepository.findAll().stream()
                .map(HolidayResponse::from)
                .toList();
    }

    /**
     * Allocates or tops up leave days for an employee, leave type, and calendar year.
     */
    @Transactional
    public LeaveBalanceResponse allocateBalance(AllocateLeaveBalanceRequest request) {
        // Step 1: Verify both the employee and leave type exist
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        LeaveType leaveType = leaveTypeRepository.findById(request.leaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found: " + request.leaveTypeId()));

        // Step 2: Load existing balance for (employee, leaveType, year) or initialize a zeroed record
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), request.leaveYear())
                .orElseGet(() -> {
                    LeaveBalance created = new LeaveBalance();
                    created.setEmployee(employee);
                    created.setLeaveType(leaveType);
                    created.setLeaveYear(request.leaveYear());
                    created.setAllocatedDays(BigDecimal.ZERO);
                    created.setUsedDays(BigDecimal.ZERO);
                    return created;
                });

        // Top up existing allocation so HR can grant additional days mid-year without losing usedDays.
        balance.setAllocatedDays(balance.getAllocatedDays().add(request.days()));
        return LeaveBalanceResponse.from(leaveBalanceRepository.save(balance));
    }

    /**
     * Lists leave balances filtered by any combination of employeeId and year.
     */
    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> listBalances(Long employeeId, Integer year) {
        List<LeaveBalance> balances;
        // Dispatch to the most specific repository query matching the provided filters
        if (employeeId != null && year != null) {
            balances = leaveBalanceRepository.findByEmployeeIdAndLeaveYear(employeeId, year);
        } else if (employeeId != null) {
            balances = leaveBalanceRepository.findByEmployeeId(employeeId);
        } else if (year != null) {
            balances = leaveBalanceRepository.findByLeaveYear(year);
        } else {
            balances = leaveBalanceRepository.findAll();
        }
        return balances.stream().map(LeaveBalanceResponse::from).toList();
    }

    /**
     * Submits a new leave request in PENDING status after validating dates, overlaps,
     * working-day count (excluding weekends and holidays), and available balance.
     */
    @Transactional
    public LeaveRequestResponse submitLeaveRequest(SubmitLeaveRequest request) {
        // Step 1: Ensure date range is chronological (endDate >= startDate)
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("End date must be on or after start date");
        }

        // Step 2: Load employee and leave type, and ensure the leave type is active
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        LeaveType leaveType = leaveTypeRepository.findById(request.leaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found: " + request.leaveTypeId()));

        if (!leaveType.isActive()) {
            throw new BusinessRuleException("Leave type " + leaveType.getCode() + " is inactive");
        }

        // Step 3: Overlap detection — block if any PENDING or APPROVED request intersects [startDate, endDate]
        boolean overlaps = leaveRequestRepository.existsOverlappingRequest(
                employee.getId(),
                List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                request.startDate(),
                request.endDate()
        );
        if (overlaps) {
            throw new ConflictException("Employee already has a pending or approved leave overlapping these dates");
        }

        // Step 4: Count business days (excluding Saturdays, Sundays, and company holidays)
        BigDecimal businessDays = calculateBusinessDays(request.startDate(), request.endDate());
        if (businessDays.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Leave request must cover at least one working day");
        }

        // Step 5: Verify the employee has sufficient remaining balance for the request's start year
        int leaveYear = request.startDate().getYear();
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), leaveYear)
                .orElseThrow(() -> new BusinessRuleException(
                        "No leave balance allocated for employee " + employee.getId()
                                + " and leave type " + leaveType.getCode() + " in " + leaveYear
                ));

        if (balance.getRemainingDays().compareTo(businessDays) < 0) {
            throw new BusinessRuleException(
                    "Insufficient leave balance: requested " + businessDays
                            + " days, remaining " + balance.getRemainingDays() + " days"
            );
        }

        // Step 6: Persist the leave request in PENDING status (balance is deducted only upon approval)
        LeaveRequest leaveRequest = new LeaveRequest();
        leaveRequest.setEmployee(employee);
        leaveRequest.setLeaveType(leaveType);
        leaveRequest.setStartDate(request.startDate());
        leaveRequest.setEndDate(request.endDate());
        leaveRequest.setDaysRequested(businessDays);
        leaveRequest.setStatus(LeaveStatus.PENDING);
        leaveRequest.setReason(request.reason());

        return LeaveRequestResponse.from(leaveRequestRepository.save(leaveRequest));
    }

    /**
     * Lists leave requests with pagination, optionally filtered by employeeId and/or status.
     */
    @Transactional(readOnly = true)
    public PageResponse<LeaveRequestResponse> listLeaveRequests(Long employeeId, LeaveStatus status, Pageable pageable) {
        Page<LeaveRequest> page;
        // Select the repository query matching the provided filter combination
        if (employeeId != null && status != null) {
            page = leaveRequestRepository.findByEmployeeIdAndStatus(employeeId, status, pageable);
        } else if (employeeId != null) {
            page = leaveRequestRepository.findByEmployeeId(employeeId, pageable);
        } else if (status != null) {
            page = leaveRequestRepository.findByStatus(status, pageable);
        } else {
            page = leaveRequestRepository.findAll(pageable);
        }
        return PageResponse.from(page.map(LeaveRequestResponse::from));
    }

    /**
     * Approves or rejects a PENDING leave request.
     * On approval, atomically deducts the requested days from the employee's balance
     * and records an audit {@link ApprovalStep}.
     */
    @Transactional
    public LeaveRequestResponse decideLeaveRequest(Long id, DecideLeaveRequest request, String approverEmail) {
        // Step 1: Load the leave request and ensure it is still PENDING
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + id));

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new ConflictException("Only PENDING leave requests can be decided");
        }

        if (request.decision() == ApprovalDecision.APPROVED) {
            // Step 2a: Fetch the balance for the leave's start year
            int leaveYear = leaveRequest.getStartDate().getYear();
            LeaveBalance balance = leaveBalanceRepository
                    .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(
                            leaveRequest.getEmployee().getId(),
                            leaveRequest.getLeaveType().getId(),
                            leaveYear
                    )
                    .orElseThrow(() -> new BusinessRuleException("Leave balance not found for year " + leaveYear));

            // Re-check balance at approval time in case another request was approved while this one was pending.
            if (balance.getRemainingDays().compareTo(leaveRequest.getDaysRequested()) < 0) {
                throw new BusinessRuleException("Insufficient remaining leave balance to approve this request");
            }

            // Step 2b: Atomically increment usedDays and mark the request APPROVED
            balance.setUsedDays(balance.getUsedDays().add(leaveRequest.getDaysRequested()));
            leaveBalanceRepository.save(balance);
            leaveRequest.setStatus(LeaveStatus.APPROVED);
        } else {
            // Step 2c: Rejection leaves balance untouched and transitions status to REJECTED
            leaveRequest.setStatus(LeaveStatus.REJECTED);
        }

        // Step 3: Record the decision audit trail in ApprovalStep
        ApprovalStep step = new ApprovalStep();
        step.setLeaveRequest(leaveRequest);
        step.setApproverEmail(approverEmail);
        step.setDecision(request.decision());
        step.setComments(request.comments());
        step.setDecidedAt(LocalDateTime.now());
        approvalStepRepository.save(step);

        // Step 4: Save updated request status and return response
        return LeaveRequestResponse.from(leaveRequestRepository.save(leaveRequest));
    }

    /**
     * Cancels a PENDING or APPROVED leave request.
     * If the request was already APPROVED, atomically restores the deducted days back to the balance.
     */
    @Transactional
    public LeaveRequestResponse cancelLeaveRequest(Long id) {
        // Step 1: Load the request and verify it is in a cancellable state (PENDING or APPROVED)
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + id));

        if (leaveRequest.getStatus() != LeaveStatus.PENDING && leaveRequest.getStatus() != LeaveStatus.APPROVED) {
            throw new ConflictException("Only PENDING or APPROVED leave requests can be cancelled");
        }

        // Step 2: If already APPROVED, credit back usedDays to the employee's balance (clamped at 0)
        if (leaveRequest.getStatus() == LeaveStatus.APPROVED) {
            int leaveYear = leaveRequest.getStartDate().getYear();
            LeaveBalance balance = leaveBalanceRepository
                    .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(
                            leaveRequest.getEmployee().getId(),
                            leaveRequest.getLeaveType().getId(),
                            leaveYear
                    )
                    .orElseThrow(() -> new BusinessRuleException("Leave balance not found for year " + leaveYear));

            BigDecimal restoredUsed = balance.getUsedDays().subtract(leaveRequest.getDaysRequested());
            balance.setUsedDays(restoredUsed.max(BigDecimal.ZERO));
            leaveBalanceRepository.save(balance);
        }

        // Step 3: Mark the request CANCELLED and persist
        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        return LeaveRequestResponse.from(leaveRequestRepository.save(leaveRequest));
    }

    /**
     * Counts inclusive working days between {@code startDate} and {@code endDate},
     * skipping Saturdays, Sundays, and any dates present in {@link HolidayCalendar}.
     */
    private BigDecimal calculateBusinessDays(LocalDate startDate, LocalDate endDate) {
        // Step 1: Fetch all company holidays within [startDate, endDate] into a fast-lookup Set
        Set<LocalDate> holidays = holidayCalendarRepository.findByHolidayDateBetween(startDate, endDate)
                .stream()
                .map(HolidayCalendar::getHolidayDate)
                .collect(Collectors.toSet());

        // Step 2: Walk day-by-day from startDate through endDate (inclusive)
        long workingDays = 0;
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            DayOfWeek day = current.getDayOfWeek();
            boolean isWeekend = (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY);
            // Count the day only if it is neither a weekend nor a configured holiday
            if (!isWeekend && !holidays.contains(current)) {
                workingDays++;
            }
            current = current.plusDays(1);
        }
        return BigDecimal.valueOf(workingDays);
    }
}
