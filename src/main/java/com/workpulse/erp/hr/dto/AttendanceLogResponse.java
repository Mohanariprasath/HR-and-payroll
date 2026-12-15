package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.AttendanceLog;
import com.workpulse.erp.hr.entity.AttendanceStatus;

import java.time.LocalDate;

/**
 * API response representation of a single daily attendance log entry.
 */
public record AttendanceLogResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        LocalDate workDate,
        AttendanceStatus status,
        String remarks
) {
    /**
     * Converts an {@link AttendanceLog} entity into an {@link AttendanceLogResponse} DTO.
     */
    public static AttendanceLogResponse from(AttendanceLog log) {
        return new AttendanceLogResponse(
                log.getId(),
                log.getEmployee().getId(),
                log.getEmployee().getEmployeeCode(),
                log.getWorkDate(),
                log.getStatus(),
                log.getRemarks()
        );
    }
}
