package com.workpulse.erp.hr.service;

import com.workpulse.erp.hr.dto.AttendanceCsvImportResult;
import com.workpulse.erp.hr.entity.AttendanceLog;
import com.workpulse.erp.hr.entity.AttendanceStatus;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.repository.AttendanceLogRepository;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Pipeline service for bulk-importing daily attendance logs from CSV files.
 * Expected format: employeeCode,workDate,status,remarks (header row optional).
 */
@Service
public class AttendanceCsvImportService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceLogRepository attendanceLogRepository;

    /**
     * Constructs the CSV import service with employee and attendance repositories.
     *
     * @param employeeRepository      used to resolve employee codes to Employee entities
     * @param attendanceLogRepository used to upsert daily attendance records
     */
    public AttendanceCsvImportService(
            EmployeeRepository employeeRepository,
            AttendanceLogRepository attendanceLogRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.attendanceLogRepository = attendanceLogRepository;
    }

    /**
     * Reads an uploaded CSV file line by line, validates each row, and upserts valid attendance logs.
     * Invalid rows are skipped and recorded in the returned error list instead of aborting the batch.
     *
     * @param file uploaded multipart CSV file
     * @return summary containing total data rows, imported count, skipped count, and error messages
     */
    @Transactional
    public AttendanceCsvImportResult importCsv(MultipartFile file) {
        int totalRows = 0;
        int importedCount = 0;
        int skippedCount = 0;
        List<String> errors = new ArrayList<>();

        // Stream the uploaded file as UTF-8 text; try-with-resources closes the reader automatically.
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();

                // Ignore blank lines anywhere in the file.
                if (trimmed.isEmpty()) {
                    continue;
                }

                // Skip an optional header row on line 1 (e.g., "employeeCode,workDate,status,remarks").
                if (lineNumber == 1 && trimmed.toLowerCase().startsWith("employeecode")) {
                    continue;
                }

                totalRows++;

                // Split with limit -1 so trailing empty columns (e.g., blank remarks) are preserved.
                String[] parts = trimmed.split(",", -1);
                if (parts.length < 3) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": expected at least 3 columns (employeeCode,workDate,status)");
                    continue;
                }

                // Extract and trim each column safely.
                String employeeCode = parts[0].trim();
                String workDateStr = parts[1].trim();
                String statusStr = parts[2].trim();
                String remarks = parts.length > 3 ? parts[3].trim() : null;

                // 1. Resolve employeeCode to an existing Employee record.
                Employee employee = employeeRepository.findByEmployeeCode(employeeCode).orElse(null);
                if (employee == null) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": unknown employeeCode '" + employeeCode + "'");
                    continue;
                }

                // 2. Parse workDate in ISO-8601 format (yyyy-MM-dd).
                LocalDate workDate;
                try {
                    workDate = LocalDate.parse(workDateStr);
                } catch (Exception ex) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": invalid workDate '" + workDateStr + "'");
                    continue;
                }

                // 3. Parse status case-insensitively against the AttendanceStatus enum.
                AttendanceStatus status;
                try {
                    status = AttendanceStatus.valueOf(statusStr.toUpperCase());
                } catch (Exception ex) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": invalid status '" + statusStr + "'");
                    continue;
                }

                // 4. Upsert by (employee, workDate) so re-importing a date updates the existing log.
                AttendanceLog log = attendanceLogRepository
                        .findByEmployeeIdAndWorkDate(employee.getId(), workDate)
                        .orElseGet(AttendanceLog::new);
                log.setEmployee(employee);
                log.setWorkDate(workDate);
                log.setStatus(status);
                log.setRemarks(remarks != null && !remarks.isEmpty() ? remarks : null);

                attendanceLogRepository.save(log);
                importedCount++;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read attendance CSV file", e);
        }

        return new AttendanceCsvImportResult(totalRows, importedCount, skippedCount, errors);
    }
}
