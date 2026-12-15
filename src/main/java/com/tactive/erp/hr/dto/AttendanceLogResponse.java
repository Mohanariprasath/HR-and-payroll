package com.tactive.erp.hr.dto;

import com.tactive.erp.hr.entity.AttendanceLog;
import com.tactive.erp.hr.entity.AttendanceStatus;

import java.time.LocalDate;

public record AttendanceLogResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        LocalDate workDate,
        AttendanceStatus status,
        String remarks
) {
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
