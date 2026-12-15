package com.tactive.erp.hr.service;

import com.tactive.erp.hr.dto.AttendanceCsvImportResult;
import com.tactive.erp.hr.entity.AttendanceLog;
import com.tactive.erp.hr.entity.AttendanceStatus;
import com.tactive.erp.hr.entity.Employee;
import com.tactive.erp.hr.repository.AttendanceLogRepository;
import com.tactive.erp.hr.repository.EmployeeRepository;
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

    public AttendanceCsvImportService(
            EmployeeRepository employeeRepository,
            AttendanceLogRepository attendanceLogRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.attendanceLogRepository = attendanceLogRepository;
    }

    @Transactional
    public AttendanceCsvImportResult importCsv(MultipartFile file) {
        int totalRows = 0;
        int importedCount = 0;
        int skippedCount = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (lineNumber == 1 && trimmed.toLowerCase().startsWith("employeecode")) {
                    // Skip optional CSV header row.
                    continue;
                }

                totalRows++;
                String[] parts = trimmed.split(",", -1);
                if (parts.length < 3) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": expected at least 3 columns (employeeCode,workDate,status)");
                    continue;
                }

                String employeeCode = parts[0].trim();
                String workDateStr = parts[1].trim();
                String statusStr = parts[2].trim();
                String remarks = parts.length > 3 ? parts[3].trim() : null;

                Employee employee = employeeRepository.findByEmployeeCode(employeeCode).orElse(null);
                if (employee == null) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": unknown employeeCode '" + employeeCode + "'");
                    continue;
                }

                LocalDate workDate;
                try {
                    workDate = LocalDate.parse(workDateStr);
                } catch (Exception ex) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": invalid workDate '" + workDateStr + "'");
                    continue;
                }

                AttendanceStatus status;
                try {
                    status = AttendanceStatus.valueOf(statusStr.toUpperCase());
                } catch (Exception ex) {
                    skippedCount++;
                    errors.add("Line " + lineNumber + ": invalid status '" + statusStr + "'");
                    continue;
                }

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
