package com.tactive.erp.hr.controller;

import com.tactive.erp.common.PageResponse;
import com.tactive.erp.hr.dto.AttendanceCsvImportResult;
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
import com.tactive.erp.hr.service.AttendanceCsvImportService;
import com.tactive.erp.hr.service.HrService;
import com.tactive.erp.hr.service.PayslipPdfService;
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

@RestController
@RequestMapping("/api/v1/hr")
public class HrController {

    private final HrService hrService;
    private final AttendanceCsvImportService csvImportService;
    private final PayslipPdfService payslipPdfService;

    public HrController(
            HrService hrService,
            AttendanceCsvImportService csvImportService,
            PayslipPdfService payslipPdfService
    ) {
        this.hrService = hrService;
        this.csvImportService = csvImportService;
        this.payslipPdfService = payslipPdfService;
    }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public DepartmentResponse createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return hrService.createDepartment(request);
    }

    @GetMapping("/departments")
    @PreAuthorize("isAuthenticated()")
    public List<DepartmentResponse> listDepartments() {
        return hrService.listDepartments();
    }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public EmployeeResponse createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        return hrService.createEmployee(request);
    }

    @GetMapping("/employees")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<EmployeeResponse> listEmployees(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return hrService.listEmployees(departmentId, PageRequest.of(page, size));
    }

    @GetMapping("/employees/{id}")
    @PreAuthorize("isAuthenticated()")
    public EmployeeResponse getEmployee(@PathVariable Long id) {
        return hrService.getEmployee(id);
    }

    @PostMapping("/employees/{id}/salary-structure")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public SalaryStructureResponse upsertSalaryStructure(
            @PathVariable Long id,
            @Valid @RequestBody CreateSalaryStructureRequest request
    ) {
        return hrService.upsertSalaryStructure(id, request);
    }

    @GetMapping("/employees/{id}/salary-structure")
    @PreAuthorize("isAuthenticated()")
    public SalaryStructureResponse getSalaryStructure(@PathVariable Long id) {
        return hrService.getSalaryStructure(id);
    }

    @PostMapping("/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public AttendanceLogResponse logAttendance(@Valid @RequestBody LogAttendanceRequest request) {
        return hrService.logAttendance(request);
    }

    @GetMapping("/attendance")
    @PreAuthorize("isAuthenticated()")
    public List<AttendanceLogResponse> listAttendance(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        return hrService.listAttendance(employeeId, year, month);
    }

    @PostMapping("/pipeline/import-attendance-csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR_ADMIN')")
    public AttendanceCsvImportResult importAttendanceCsv(@RequestParam("file") MultipartFile file) {
        return csvImportService.importCsv(file);
    }

    @PostMapping("/payroll/run")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PAYROLL_OFFICER', 'HR_ADMIN')")
    public PayrollRunResponse runPayroll(@Valid @RequestBody RunPayrollRequest request) {
        return hrService.runPayroll(request);
    }

    @GetMapping("/payroll/runs")
    @PreAuthorize("isAuthenticated()")
    public List<PayrollRunResponse> listPayrollRuns() {
        return hrService.listPayrollRuns();
    }

    @GetMapping("/payroll/runs/{id}/payslips")
    @PreAuthorize("isAuthenticated()")
    public List<PayslipResponse> listPayslipsForRun(@PathVariable Long id) {
        return hrService.listPayslipsForRun(id);
    }

    @GetMapping(value = "/payslips/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> downloadPayslipPdf(@PathVariable Long id) {
        byte[] pdfBytes = payslipPdfService.generatePayslipPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=payslip-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}
