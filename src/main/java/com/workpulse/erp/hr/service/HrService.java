package com.workpulse.erp.hr.service;

import com.workpulse.erp.auth.CurrentUser;
import com.workpulse.erp.common.PageResponse;
import com.workpulse.erp.common.exception.ConflictException;
import com.workpulse.erp.common.exception.ResourceNotFoundException;
import com.workpulse.erp.hr.dto.AttendanceLogResponse;
import com.workpulse.erp.hr.dto.CreateDepartmentRequest;
import com.workpulse.erp.hr.dto.CreateEmployeeRequest;
import com.workpulse.erp.hr.dto.CreateSalaryStructureRequest;
import com.workpulse.erp.hr.dto.DepartmentResponse;
import com.workpulse.erp.hr.dto.EmployeeResponse;
import com.workpulse.erp.hr.dto.LogAttendanceRequest;
import com.workpulse.erp.hr.dto.PayrollRunResponse;
import com.workpulse.erp.hr.dto.PayslipResponse;
import com.workpulse.erp.hr.dto.RunPayrollRequest;
import com.workpulse.erp.hr.dto.SalaryStructureResponse;
import com.workpulse.erp.hr.entity.AttendanceLog;
import com.workpulse.erp.hr.entity.AttendanceStatus;
import com.workpulse.erp.hr.entity.Department;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.entity.PayrollRun;
import com.workpulse.erp.hr.entity.Payslip;
import com.workpulse.erp.hr.entity.SalaryStructure;
import com.workpulse.erp.hr.repository.AttendanceLogRepository;
import com.workpulse.erp.hr.repository.DepartmentRepository;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import com.workpulse.erp.hr.repository.PayrollRunRepository;
import com.workpulse.erp.hr.repository.PayslipRepository;
import com.workpulse.erp.hr.repository.SalaryStructureRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Core business service for HR operations: departments, employees, salary structures,
 * attendance logging, and monthly payroll execution.
 */
@Service
public class HrService {

    /** Half-day unpaid leave/absence counts as 0.50 of a full day. */
    private static final BigDecimal HALF_DAY_WEIGHT = new BigDecimal("0.50");

    /** Full-day unpaid leave or absence counts as 1.00 day. */
    private static final BigDecimal FULL_DAY_WEIGHT = BigDecimal.ONE;

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final AttendanceLogRepository attendanceLogRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final PayslipRepository payslipRepository;

    /**
     * Constructs the HR service with all required JPA repositories.
     *
     * @param departmentRepository      department persistence
     * @param employeeRepository        employee persistence
     * @param salaryStructureRepository salary structure persistence
     * @param attendanceLogRepository   attendance log persistence
     * @param payrollRunRepository      payroll run persistence
     * @param payslipRepository         payslip persistence
     */
    public HrService(
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            SalaryStructureRepository salaryStructureRepository,
            AttendanceLogRepository attendanceLogRepository,
            PayrollRunRepository payrollRunRepository,
            PayslipRepository payslipRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.salaryStructureRepository = salaryStructureRepository;
        this.attendanceLogRepository = attendanceLogRepository;
        this.payrollRunRepository = payrollRunRepository;
        this.payslipRepository = payslipRepository;
    }

    /**
     * Creates a new department after verifying its code is unique.
     *
     * @param request department code and name
     * @return the persisted department DTO
     * @throws ConflictException if the department code already exists
     */
    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        String cleanCode = request.code().trim();
        String cleanName = request.name().trim();

        // Enforce unique department codes before inserting.
        if (departmentRepository.existsByCode(cleanCode)) {
            throw new ConflictException("Department code already exists: " + request.code());
        }

        Department dept = new Department();
        dept.setCode(cleanCode);
        dept.setName(cleanName);

        Department saved = departmentRepository.save(dept);
        return DepartmentResponse.from(saved);
    }

    /**
     * Returns all departments mapped to response DTOs.
     *
     * @return list of all departments
     */
    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments() {
        return departmentRepository.findAll().stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    /**
     * Creates a new employee record after validating uniqueness of employee code and email
     * and confirming that the target department exists.
     *
     * @param request employee creation payload
     * @return the newly created employee DTO
     * @throws ConflictException         if employeeCode or email is already taken
     * @throws ResourceNotFoundException if the referenced department does not exist
     */
    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        String cleanCode = request.employeeCode().trim();
        String cleanEmail = request.email().trim();

        // Guard against duplicate employee codes or email addresses.
        if (employeeRepository.existsByEmployeeCode(cleanCode)) {
            throw new ConflictException("Employee code already exists: " + request.employeeCode());
        }
        if (employeeRepository.existsByEmail(cleanEmail)) {
            throw new ConflictException("Employee email already exists: " + request.email());
        }

        // Look up the department so the foreign-key association is valid.
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        Employee employee = new Employee();
        employee.setEmployeeCode(cleanCode);
        employee.setFullName(request.fullName().trim());
        employee.setEmail(cleanEmail);
        employee.setDepartment(department);
        employee.setDesignation(request.designation().trim());
        employee.setJoiningDate(request.joiningDate());

        Employee saved = employeeRepository.save(employee);
        return EmployeeResponse.from(saved);
    }

    /**
     * Lists employees in a paginated response, optionally filtered by department ID.
     *
     * @param departmentId optional department filter; if null, returns all employees
     * @param pageable     pagination and sorting parameters
     * @return paginated employee DTOs
     */
    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> listEmployees(Long departmentId, Pageable pageable) {
        // Choose filtered or unfiltered query based on whether departmentId was provided.
        Page<Employee> page = (departmentId != null)
                ? employeeRepository.findByDepartmentId(departmentId, pageable)
                : employeeRepository.findAll(pageable);

        return PageResponse.from(page.map(EmployeeResponse::from));
    }

    /**
     * Fetches a single employee by ID.
     *
     * @param id employee primary key
     * @return employee DTO
     * @throws ResourceNotFoundException if no employee exists with the given ID
     */
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
        return EmployeeResponse.from(employee);
    }

    /**
     * Creates or updates an employee's salary structure.
     *
     * @param employeeId employee primary key
     * @param request    salary components (basic, allowances, tax) and effective date
     * @return the saved salary structure DTO
     * @throws ResourceNotFoundException if the employee does not exist
     */
    @Transactional
    public SalaryStructureResponse upsertSalaryStructure(Long employeeId, CreateSalaryStructureRequest request) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));

        // Each employee has one active salary structure; update in place if it already exists.
        SalaryStructure structure = salaryStructureRepository.findByEmployeeId(employeeId)
                .orElseGet(SalaryStructure::new);
        structure.setEmployee(employee);
        structure.setBasicSalary(request.basicSalary());
        structure.setAllowances(request.allowances());
        structure.setTaxDeduction(request.taxDeduction());
        structure.setEffectiveFrom(request.effectiveFrom());

        SalaryStructure saved = salaryStructureRepository.save(structure);
        return SalaryStructureResponse.from(saved);
    }

    /**
     * Retrieves the salary structure for a given employee.
     *
     * @param employeeId employee primary key
     * @return salary structure DTO
     * @throws ResourceNotFoundException if no salary structure is configured for the employee
     */
    @Transactional(readOnly = true)
    public SalaryStructureResponse getSalaryStructure(Long employeeId) {
        SalaryStructure structure = salaryStructureRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary structure not found for employee: " + employeeId
                ));
        return SalaryStructureResponse.from(structure);
    }

    /**
     * Records or updates an employee's attendance for a specific work date.
     *
     * @param request employee ID, work date, attendance status, and optional remarks
     * @return the persisted attendance log DTO
     * @throws ResourceNotFoundException if the employee does not exist
     */
    @Transactional
    public AttendanceLogResponse logAttendance(LogAttendanceRequest request) {
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + request.employeeId()));

        // Upsert by (employee, workDate) so re-logging a date corrects the status cleanly.
        AttendanceLog log = attendanceLogRepository
                .findByEmployeeIdAndWorkDate(employee.getId(), request.workDate())
                .orElseGet(AttendanceLog::new);
        log.setEmployee(employee);
        log.setWorkDate(request.workDate());
        log.setStatus(request.status());
        log.setRemarks(request.remarks());

        AttendanceLog saved = attendanceLogRepository.save(log);
        return AttendanceLogResponse.from(saved);
    }

    /**
     * Queries attendance logs using optional employee ID and year/month filters.
     *
     * @param employeeId optional employee primary key
     * @param year       optional year (must be paired with month to filter by date range)
     * @param month      optional month 1-12 (must be paired with year)
     * @return matching attendance log DTOs
     */
    @Transactional(readOnly = true)
    public List<AttendanceLogResponse> listAttendance(Long employeeId, Integer year, Integer month) {
        List<AttendanceLog> logs;

        // If both year and month are given, bound the query to the first and last day of that month.
        if (year != null && month != null) {
            YearMonth ym = YearMonth.of(year, month);
            LocalDate start = ym.atDay(1);
            LocalDate end = ym.atEndOfMonth();

            logs = (employeeId != null)
                    ? attendanceLogRepository.findByEmployeeIdAndWorkDateBetween(employeeId, start, end)
                    : attendanceLogRepository.findByWorkDateBetween(start, end);
        } else if (employeeId != null) {
            // Otherwise filter by employee alone if provided.
            logs = attendanceLogRepository.findByEmployeeId(employeeId);
        } else {
            // No filters provided: return all attendance logs.
            logs = attendanceLogRepository.findAll();
        }

        return logs.stream().map(AttendanceLogResponse::from).toList();
    }

    /**
     * Executes payroll for a given (year, month) in a single atomic transaction.
     * Period-locking prevents accidental double-payment for the same month.
     *
     * @param request pay year and pay month to process
     * @return summary of the completed payroll run
     * @throws ConflictException if payroll has already been run for the requested period
     */
    @Transactional
    public PayrollRunResponse runPayroll(RunPayrollRequest request) {
        // Period-locking check: fail fast if a PayrollRun already exists for this (year, month)
        // so employees cannot be paid twice for the same calendar month.
        if (payrollRunRepository.existsByPayYearAndPayMonth(request.payYear(), request.payMonth())) {
            throw new ConflictException(
                    "Payroll already completed for period " + request.payYear() + "-" + request.payMonth()
            );
        }

        // Compute the exact calendar boundaries and total days for the target month.
        YearMonth period = YearMonth.of(request.payYear(), request.payMonth());
        LocalDate start = period.atDay(1);
        LocalDate end = period.atEndOfMonth();
        int daysInMonth = period.lengthOfMonth();

        List<Employee> activeEmployees = employeeRepository.findByActiveTrue();
        List<Payslip> generatedPayslips = new ArrayList<>();
        BigDecimal totalNetPay = BigDecimal.ZERO;

        // Persist the parent PayrollRun record first so each child Payslip can reference its ID.
        PayrollRun run = new PayrollRun();
        run.setPayYear(request.payYear());
        run.setPayMonth(request.payMonth());
        run.setStatus("COMPLETED");
        run.setTotalEmployees(0);
        run.setTotalNetPay(BigDecimal.ZERO);
        run.setRunBy(CurrentUser.email());
        run.setRunAt(LocalDateTime.now());
        run = payrollRunRepository.save(run);

        for (Employee employee : activeEmployees) {
            Optional<SalaryStructure> optSalary = salaryStructureRepository.findByEmployeeId(employee.getId());
            if (optSalary.isEmpty()) {
                // Skip employees without a configured salary structure.
                continue;
            }

            SalaryStructure salary = optSalary.get();
            // Gross pay is the sum of base salary and fixed monthly allowances.
            BigDecimal grossPay = salary.getBasicSalary().add(salary.getAllowances());

            // Fetch all attendance logs for this employee within the pay period.
            List<AttendanceLog> logs = attendanceLogRepository
                    .findByEmployeeIdAndWorkDateBetween(employee.getId(), start, end);

            // Tally unpaid days: ABSENT and UNPAID_LEAVE count as 1.00 day; HALF_DAY counts as 0.50 day.
            BigDecimal unpaidDays = BigDecimal.ZERO;
            for (AttendanceLog log : logs) {
                if (log.getStatus() == AttendanceStatus.ABSENT || log.getStatus() == AttendanceStatus.UNPAID_LEAVE) {
                    unpaidDays = unpaidDays.add(FULL_DAY_WEIGHT);
                } else if (log.getStatus() == AttendanceStatus.HALF_DAY) {
                    unpaidDays = unpaidDays.add(HALF_DAY_WEIGHT);
                }
            }

            // Pro-rata unpaid deduction calculation:
            // 1. Divide grossPay by daysInMonth with 6-decimal intermediate precision to avoid rounding drift.
            BigDecimal dailyRate = grossPay.divide(BigDecimal.valueOf(daysInMonth), 6, RoundingMode.HALF_UP);
            // 2. Multiply dailyRate by unpaidDays and round to 2 decimal places (cents).
            BigDecimal unpaidDeduction = dailyRate.multiply(unpaidDays).setScale(2, RoundingMode.HALF_UP);
            BigDecimal taxDeduction = salary.getTaxDeduction();

            // 3. Subtract unpaid and tax deductions from gross pay to get net pay.
            BigDecimal netPay = grossPay.subtract(unpaidDeduction).subtract(taxDeduction);
            if (netPay.compareTo(BigDecimal.ZERO) < 0) {
                // Floor net pay at zero so deductions never produce negative payouts.
                netPay = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                netPay = netPay.setScale(2, RoundingMode.HALF_UP);
            }

            // Build the payslip snapshot for this employee and accumulate totals.
            Payslip payslip = new Payslip();
            payslip.setPayrollRun(run);
            payslip.setEmployee(employee);
            payslip.setGrossPay(grossPay.setScale(2, RoundingMode.HALF_UP));
            payslip.setUnpaidDeduction(unpaidDeduction);
            payslip.setTaxDeduction(taxDeduction.setScale(2, RoundingMode.HALF_UP));
            payslip.setNetPay(netPay);
            payslip.setWorkingDays(daysInMonth);
            payslip.setUnpaidDays(unpaidDays.setScale(2, RoundingMode.HALF_UP));

            generatedPayslips.add(payslip);
            totalNetPay = totalNetPay.add(netPay);
        }

        // Batch-save all generated payslips, then update the parent run's summary totals.
        payslipRepository.saveAll(generatedPayslips);
        run.setTotalEmployees(generatedPayslips.size());
        run.setTotalNetPay(totalNetPay.setScale(2, RoundingMode.HALF_UP));
        return PayrollRunResponse.from(payrollRunRepository.save(run));
    }

    /**
     * Lists all payroll runs stored in the system.
     *
     * @return list of payroll run summary DTOs
     */
    @Transactional(readOnly = true)
    public List<PayrollRunResponse> listPayrollRuns() {
        return payrollRunRepository.findAll().stream()
                .map(PayrollRunResponse::from)
                .toList();
    }

    /**
     * Lists all payslips belonging to a specific payroll run.
     *
     * @param payrollRunId payroll run primary key
     * @return list of payslip DTOs for that run
     * @throws ResourceNotFoundException if the payroll run does not exist
     */
    @Transactional(readOnly = true)
    public List<PayslipResponse> listPayslipsForRun(Long payrollRunId) {
        if (!payrollRunRepository.existsById(payrollRunId)) {
            throw new ResourceNotFoundException("Payroll run not found: " + payrollRunId);
        }
        return payslipRepository.findByPayrollRunId(payrollRunId).stream()
                .map(PayslipResponse::from)
                .toList();
    }
}
