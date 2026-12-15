package com.tactive.erp.leave.service;

import com.tactive.erp.common.PageResponse;
import com.tactive.erp.common.exception.BusinessRuleException;
import com.tactive.erp.common.exception.ConflictException;
import com.tactive.erp.common.exception.ResourceNotFoundException;
import com.tactive.erp.hr.entity.Employee;
import com.tactive.erp.hr.repository.EmployeeRepository;
import com.tactive.erp.leave.dto.AllocateLeaveBalanceRequest;
import com.tactive.erp.leave.dto.CreateHolidayRequest;
import com.tactive.erp.leave.dto.CreateLeaveTypeRequest;
import com.tactive.erp.leave.dto.DecideLeaveRequest;
import com.tactive.erp.leave.dto.HolidayResponse;
import com.tactive.erp.leave.dto.LeaveBalanceResponse;
import com.tactive.erp.leave.dto.LeaveRequestResponse;
import com.tactive.erp.leave.dto.LeaveTypeResponse;
import com.tactive.erp.leave.dto.SubmitLeaveRequest;
import com.tactive.erp.leave.entity.ApprovalDecision;
import com.tactive.erp.leave.entity.ApprovalStep;
import com.tactive.erp.leave.entity.HolidayCalendar;
import com.tactive.erp.leave.entity.LeaveBalance;
import com.tactive.erp.leave.entity.LeaveRequest;
import com.tactive.erp.leave.entity.LeaveStatus;
import com.tactive.erp.leave.entity.LeaveType;
import com.tactive.erp.leave.repository.ApprovalStepRepository;
import com.tactive.erp.leave.repository.HolidayCalendarRepository;
import com.tactive.erp.leave.repository.LeaveBalanceRepository;
import com.tactive.erp.leave.repository.LeaveRequestRepository;
import com.tactive.erp.leave.repository.LeaveTypeRepository;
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

    @Transactional
    public LeaveTypeResponse createLeaveType(CreateLeaveTypeRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (leaveTypeRepository.existsByCode(normalizedCode)) {
            throw new ConflictException("Leave type with code " + normalizedCode + " already exists");
        }

        LeaveType leaveType = new LeaveType();
        leaveType.setCode(normalizedCode);
        leaveType.setName(request.name().trim());
        leaveType.setAnnualAllowance(request.annualAllowance());
        leaveType.setPaid(request.paid());
        leaveType.setActive(true);

        return LeaveTypeResponse.from(leaveTypeRepository.save(leaveType));
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeResponse> listLeaveTypes() {
        return leaveTypeRepository.findAll().stream()
                .map(LeaveTypeResponse::from)
                .toList();
    }

    @Transactional
    public HolidayResponse createHoliday(CreateHolidayRequest request) {
        if (holidayCalendarRepository.existsByHolidayDate(request.holidayDate())) {
            throw new ConflictException("Holiday already exists on " + request.holidayDate());
        }

        HolidayCalendar holiday = new HolidayCalendar();
        holiday.setHolidayDate(request.holidayDate());
        holiday.setName(request.name().trim());

        return HolidayResponse.from(holidayCalendarRepository.save(holiday));
    }

    @Transactional(readOnly = true)
    public List<HolidayResponse> listHolidays() {
        return holidayCalendarRepository.findAll().stream()
                .map(HolidayResponse::from)
                .toList();
    }

    @Transactional
    public LeaveBalanceResponse allocateBalance(AllocateLeaveBalanceRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        LeaveType leaveType = leaveTypeRepository.findById(request.leaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found: " + request.leaveTypeId()));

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

    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> listBalances(Long employeeId, Integer year) {
        List<LeaveBalance> balances;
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

    @Transactional
    public LeaveRequestResponse submitLeaveRequest(SubmitLeaveRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("End date must be on or after start date");
        }

        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));
        LeaveType leaveType = leaveTypeRepository.findById(request.leaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found: " + request.leaveTypeId()));

        if (!leaveType.isActive()) {
            throw new BusinessRuleException("Leave type " + leaveType.getCode() + " is inactive");
        }

        boolean overlaps = leaveRequestRepository.existsOverlappingRequest(
                employee.getId(),
                List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                request.startDate(),
                request.endDate()
        );
        if (overlaps) {
            throw new ConflictException("Employee already has a pending or approved leave overlapping these dates");
        }

        BigDecimal businessDays = calculateBusinessDays(request.startDate(), request.endDate());
        if (businessDays.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Leave request must cover at least one working day");
        }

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

    @Transactional(readOnly = true)
    public PageResponse<LeaveRequestResponse> listLeaveRequests(Long employeeId, LeaveStatus status, Pageable pageable) {
        Page<LeaveRequest> page;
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

    @Transactional
    public LeaveRequestResponse decideLeaveRequest(Long id, DecideLeaveRequest request, String approverEmail) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + id));

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new ConflictException("Only PENDING leave requests can be decided");
        }

        if (request.decision() == ApprovalDecision.APPROVED) {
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

            balance.setUsedDays(balance.getUsedDays().add(leaveRequest.getDaysRequested()));
            leaveBalanceRepository.save(balance);
            leaveRequest.setStatus(LeaveStatus.APPROVED);
        } else {
            leaveRequest.setStatus(LeaveStatus.REJECTED);
        }

        ApprovalStep step = new ApprovalStep();
        step.setLeaveRequest(leaveRequest);
        step.setApproverEmail(approverEmail);
        step.setDecision(request.decision());
        step.setComments(request.comments());
        step.setDecidedAt(LocalDateTime.now());
        approvalStepRepository.save(step);

        return LeaveRequestResponse.from(leaveRequestRepository.save(leaveRequest));
    }

    @Transactional
    public LeaveRequestResponse cancelLeaveRequest(Long id) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + id));

        if (leaveRequest.getStatus() != LeaveStatus.PENDING && leaveRequest.getStatus() != LeaveStatus.APPROVED) {
            throw new ConflictException("Only PENDING or APPROVED leave requests can be cancelled");
        }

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

        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        return LeaveRequestResponse.from(leaveRequestRepository.save(leaveRequest));
    }

    private BigDecimal calculateBusinessDays(LocalDate startDate, LocalDate endDate) {
        Set<LocalDate> holidays = holidayCalendarRepository.findByHolidayDateBetween(startDate, endDate)
                .stream()
                .map(HolidayCalendar::getHolidayDate)
                .collect(Collectors.toSet());

        long workingDays = 0;
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            DayOfWeek day = current.getDayOfWeek();
            boolean isWeekend = (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY);
            if (!isWeekend && !holidays.contains(current)) {
                workingDays++;
            }
            current = current.plusDays(1);
        }
        return BigDecimal.valueOf(workingDays);
    }
}
