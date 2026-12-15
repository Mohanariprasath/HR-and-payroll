package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Validated request payload for logging or updating an employee's attendance on a given date.
 */
public record LogAttendanceRequest(
        @NotNull Long employeeId,
        @NotNull LocalDate workDate,
        @NotNull AttendanceStatus status,
        @Size(max = 255) String remarks
) {
}
