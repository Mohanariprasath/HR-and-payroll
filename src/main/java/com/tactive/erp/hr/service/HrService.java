package com.tactive.erp.hr.service;

import com.tactive.erp.auth.CurrentUser;
import com.tactive.erp.common.PageResponse;
import com.tactive.erp.common.exception.ConflictException;
import com.tactive.erp.common.exception.ResourceNotFoundException;
import com.tactive.erp.hr.dto.AttendanceLogResponse;
import com.tactive.erp.hr.dto.CreateDepartmentRequest;
import com.tactive.erp.hr.dto.CreateEmployeeRequest;
import com.tactive.erp.hr.dto.CreateSalaryStructureRequest;
import com.tactive.erp.hr.dto.DepartmentResponse;
import com.tactive.erp.hr.dto.EmployeeResponse;
import com.tactive.erp.hr.dto.LogAttendanceRequest;
import com.tactive.erp.hr.dto.PayrollRunResponse;
import com.tactive.erp.hr.dto.PayslipResponse;
import com.tactive.erp.hr.dto.RunPayrollRequest;
import com.tactive.erp.hr.dto.SalaryStructureResponse;
import com.tactive.erp.hr.entity.AttendanceLog;
import com.tactive.erp.hr.entity.AttendanceStatus;
import com.tactive.erp.hr.entity.Department;
import com.tactive.erp.hr.entity.Employee;
import com.tactive.erp.hr.entity.PayrollRun;
import com.tactive.erp.hr.entity.Payslip;
import com.tactive.erp.hr.entity.SalaryStructure;
import com.tactive.erp.hr.repository.AttendanceLogRepository;
import com.tactive.erp.hr.repository.DepartmentRepository;
import com.tactive.erp.hr.repository.EmployeeRepository;
import com.tactive.erp.hr.repository.PayrollRunRepository;
import com.tactive.erp.hr.repository.PayslipRepository;
import com.tactive.erp.hr.repository.SalaryStructureRepository;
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

@Service
public class HrService {

    private static final BigDecimal HALF_DAY_WEIGHT = new BigDecimal("0.50");
    private static final BigDecimal FULL_DAY_WEIGHT = BigDecimal.ONE;

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final AttendanceLogRepository attendanceLogRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final PayslipRepository payslipRepository;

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

    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        if (departmentRepository.existsByCode(request.code().trim())) {
            throw new ConflictException("Department code already exists: " + request.code());
        }
        Department dept = new Department();
        dept.setCode(request.code().trim());
        dept.setName(request.name().trim());
        return DepartmentResponse.from(departmentRepository.save(dept));
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments() {
        return departmentRepository.findAll().stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        if (employeeRepository.existsByEmployeeCode(request.employeeCode().trim())) {
            throw new ConflictException("Employee code already exists: " + request.employeeCode());
        }
        if (employeeRepository.existsByEmail(request.email().trim())) {
            throw new ConflictException("Employee email already exists: " + request.email());
        }
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + request.departmentId()));

        Employee employee = new Employee();
        employee.setEmployeeCode(request.employeeCode().trim());
        employee.setFullName(request.fullName().trim());
        employee.setEmail(request.email().trim());
        employee.setDepartment(department);
        employee.setDesignation(request.designation().trim());
        employee.setJoiningDate(request.joiningDate());
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> listEmployees(Long departmentId, Pageable pageable) {
        Page<Employee> page = (departmentId != null)
                ? employeeRepository.findByDepartmentId(departmentId, pageable)
                : employeeRepository.findAll(pageable);
        return PageResponse.from(page.map(EmployeeResponse::from));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
        return EmployeeResponse.from(employee);
    }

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

        return SalaryStructureResponse.from(salaryStructureRepository.save(structure));
    }

    @Transactional(readOnly = true)
    public SalaryStructureResponse getSalaryStructure(Long employeeId) {
        SalaryStructure structure = salaryStructureRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Salary structure not found for employee: " + employeeId));
        return SalaryStructureResponse.from(structure);
    }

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

        return AttendanceLogResponse.from(attendanceLogRepository.save(log));
    }

    @Transactional(readOnly = true)
    public List<AttendanceLogResponse> listAttendance(Long employeeId, Integer year, Integer month) {
        List<AttendanceLog> logs;
        if (year != null && month != null) {
            YearMonth ym = YearMonth.of(year, month);
            LocalDate start = ym.atDay(1);
            LocalDate end = ym.atEndOfMonth();
            logs = (employeeId != null)
                    ? attendanceLogRepository.findByEmployeeIdAndWorkDateBetween(employeeId, start, end)
                    : attendanceLogRepository.findByWorkDateBetween(start, end);
        } else if (employeeId != null) {
            logs = attendanceLogRepository.findByEmployeeId(employeeId);
        } else {
            logs = attendanceLogRepository.findAll();
        }
        return logs.stream().map(AttendanceLogResponse::from).toList();
    }

    /**
     * Executes payroll for a given (year, month) in a single atomic transaction.
     * Period-locking prevents accidental double-payment for the same month.
     */
    @Transactional
    public PayrollRunResponse runPayroll(RunPayrollRequest request) {
        if (payrollRunRepository.existsByPayYearAndPayMonth(request.payYear(), request.payMonth())) {
            throw new ConflictException(
                    "Payroll already completed for period " + request.payYear() + "-" + request.payMonth()
            );
        }

        YearMonth period = YearMonth.of(request.payYear(), request.payMonth());
        LocalDate start = period.atDay(1);
        LocalDate end = period.atEndOfMonth();
        int daysInMonth = period.lengthOfMonth();

        List<Employee> activeEmployees = employeeRepository.findByActiveTrue();
        List<Payslip> generatedPayslips = new ArrayList<>();
        BigDecimal totalNetPay = BigDecimal.ZERO;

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
            BigDecimal grossPay = salary.getBasicSalary().add(salary.getAllowances());

            List<AttendanceLog> logs = attendanceLogRepository
                    .findByEmployeeIdAndWorkDateBetween(employee.getId(), start, end);

            BigDecimal unpaidDays = BigDecimal.ZERO;
            for (AttendanceLog log : logs) {
                if (log.getStatus() == AttendanceStatus.ABSENT || log.getStatus() == AttendanceStatus.UNPAID_LEAVE) {
                    unpaidDays = unpaidDays.add(FULL_DAY_WEIGHT);
                } else if (log.getStatus() == AttendanceStatus.HALF_DAY) {
                    unpaidDays = unpaidDays.add(HALF_DAY_WEIGHT);
                }
            }

            // Pro-rata unpaid deduction: (grossPay / daysInMonth) * unpaidDays
            BigDecimal dailyRate = grossPay.divide(BigDecimal.valueOf(daysInMonth), 6, RoundingMode.HALF_UP);
            BigDecimal unpaidDeduction = dailyRate.multiply(unpaidDays).setScale(2, RoundingMode.HALF_UP);
            BigDecimal taxDeduction = salary.getTaxDeduction();

            BigDecimal netPay = grossPay.subtract(unpaidDeduction).subtract(taxDeduction);
            if (netPay.compareTo(BigDecimal.ZERO) < 0) {
                // Floor net pay at zero so deductions never produce negative payouts.
                netPay = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                netPay = netPay.setScale(2, RoundingMode.HALF_UP);
            }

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

        payslipRepository.saveAll(generatedPayslips);
        run.setTotalEmployees(generatedPayslips.size());
        run.setTotalNetPay(totalNetPay.setScale(2, RoundingMode.HALF_UP));
        return PayrollRunResponse.from(payrollRunRepository.save(run));
    }

    @Transactional(readOnly = true)
    public List<PayrollRunResponse> listPayrollRuns() {
        return payrollRunRepository.findAll().stream()
                .map(PayrollRunResponse::from)
                .toList();
    }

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
