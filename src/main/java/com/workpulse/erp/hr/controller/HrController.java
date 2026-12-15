package com.workpulse.erp.hr.controller;

import com.workpulse.erp.common.PageResponse;
import com.workpulse.erp.hr.dto.AttendanceCsvImportResult;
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
import com.workpulse.erp.hr.service.AttendanceCsvImportService;
import com.workpulse.erp.hr.service.HrService;
import com.workpulse.erp.hr.service.PayslipPdfService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller exposing HR, attendance, payroll, and payslip endpoints under {@code /api/v1/hr}.
 * Role-based {@code @PreAuthorize} annotations restrict mutating operations to HR/admin/payroll roles,
 * while read operations are available to any authenticated user.
 */
@RestController
@RequestMapping("/api/v1/hr")
public class HrController {

    private final HrService hrService;
    private final AttendanceCsvImportService csvImportService;
    private final PayslipPdfService payslipPdfService;

    /**
     * Constructs the controller with its required HR, CSV import, and PDF generation services.
     *
     * @param hrService        core HR and payroll business service
     * @param csvImportService bulk attendance CSV importer
     * @param payslipPdfService OpenPDF payslip generator
     */
    public HrController(
            HrService hrService,
            AttendanceCsvImportService csvImportService,
            PayslipPdfService payslipPdfService
    ) {
        this.hrService = hrService;
        this.csvImportService = csvImportService;
        this.payslipPdfService = payslipPdfService;
    }

    /**
     * Creates a new department (e.g., Engineering, Finance).
     *
     * @param request validated department code and name
     * @return the newly created department
     */
    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public DepartmentResponse createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return hrService.createDepartment(request);
    }

    /**
     * Lists all departments in the organization.
     *
     * @return list of department records
     */
    @GetMapping("/departments")
    @PreAuthorize("isAuthenticated()")
    public List<DepartmentResponse> listDepartments() {
        return hrService.listDepartments();
    }

    /**
     * Onboards a new employee and assigns them to an existing department.
     *
     * @param request validated employee profile details
     * @return the newly created employee record
     */
    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public EmployeeResponse createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        return hrService.createEmployee(request);
    }

    /**
     * Returns a paginated list of employees, optionally filtered by department.
     *
     * @param departmentId optional department ID filter
     * @param page         zero-based page index (defaults to 0)
     * @param size         number of records per page (defaults to 20)
     * @return paginated employee response
     */
    @GetMapping("/employees")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<EmployeeResponse> listEmployees(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        // Wrap page and size into Spring Data's PageRequest before delegating.
        PageRequest pageable = PageRequest.of(page, size);
        return hrService.listEmployees(departmentId, pageable);
    }

    /**
     * Fetches a single employee profile by ID.
     *
     * @param id employee primary key
     * @return employee details
     */
    @GetMapping("/employees/{id}")
    @PreAuthorize("isAuthenticated()")
    public EmployeeResponse getEmployee(@PathVariable Long id) {
        return hrService.getEmployee(id);
    }

    /**
     * Creates or updates an employee's salary structure (basic salary, allowances, and tax).
     *
     * @param id      employee primary key
     * @param request validated salary components and effective date
     * @return the saved salary structure
     */
    @PostMapping("/employees/{id}/salary-structure")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public SalaryStructureResponse upsertSalaryStructure(
            @PathVariable Long id,
            @Valid @RequestBody CreateSalaryStructureRequest request
    ) {
        return hrService.upsertSalaryStructure(id, request);
    }

    /**
     * Retrieves the active salary structure for an employee.
     *
     * @param id employee primary key
     * @return the employee's salary structure
     */
    @GetMapping("/employees/{id}/salary-structure")
    @PreAuthorize("isAuthenticated()")
    public SalaryStructureResponse getSalaryStructure(@PathVariable Long id) {
        return hrService.getSalaryStructure(id);
    }

    /**
     * Logs or updates a single day's attendance status for an employee.
     *
     * @param request validated employee ID, work date, status, and optional remarks
     * @return the persisted attendance log
     */
    @PostMapping("/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public AttendanceLogResponse logAttendance(@Valid @RequestBody LogAttendanceRequest request) {
        return hrService.logAttendance(request);
    }

    /**
     * Queries attendance logs with optional employee and year/month filters.
     *
     * @param employeeId optional employee ID filter
     * @param year       optional 4-digit year (used together with month)
     * @param month      optional 1-12 month number (used together with year)
     * @return matching attendance records
     */
    @GetMapping("/attendance")
    @PreAuthorize("isAuthenticated()")
    public List<AttendanceLogResponse> listAttendance(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        return hrService.listAttendance(employeeId, year, month);
    }

    /**
     * Bulk-imports attendance records from an uploaded CSV file.
     *
     * @param file multipart CSV file containing {@code employeeCode,workDate,status,remarks} rows
     * @return import summary with counts and per-line error messages
     */
    @PostMapping("/pipeline/import-attendance-csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public AttendanceCsvImportResult importAttendanceCsv(@RequestParam("file") MultipartFile file) {
        return csvImportService.importCsv(file);
    }

    /**
     * Executes monthly payroll for all active employees with configured salary structures.
     *
     * @param request validated pay year and pay month
     * @return summary of the completed payroll run
     */
    @PostMapping("/payroll/run")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PAYROLL_OFFICER', 'HR_ADMIN')")
    public PayrollRunResponse runPayroll(@Valid @RequestBody RunPayrollRequest request) {
        return hrService.runPayroll(request);
    }

    /**
     * Lists all historical payroll runs.
     *
     * @return list of payroll run summaries
     */
    @GetMapping("/payroll/runs")
    @PreAuthorize("isAuthenticated()")
    public List<PayrollRunResponse> listPayrollRuns() {
        return hrService.listPayrollRuns();
    }

    /**
     * Lists all individual payslips generated under a specific payroll run.
     *
     * @param id payroll run primary key
     * @return list of payslips for that run
     */
    @GetMapping("/payroll/runs/{id}/payslips")
    @PreAuthorize("isAuthenticated()")
    public List<PayslipResponse> listPayslipsForRun(@PathVariable Long id) {
        return hrService.listPayslipsForRun(id);
    }

    /**
     * Generates and streams a downloadable PDF payslip for the given payslip ID.
     *
     * @param id payslip primary key
     * @return HTTP 200 response with PDF bytes and attachment Content-Disposition header
     */
    @GetMapping(value = "/payslips/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> downloadPayslipPdf(@PathVariable Long id) {
        // Render the PDF in memory using OpenPDF.
        byte[] pdfBytes = payslipPdfService.generatePayslipPdf(id);

        // Suggest a friendly download filename (e.g., payslip-42.pdf) to the browser.
        String contentDisposition = "attachment; filename=payslip-" + id + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}
