package com.tactive.erp.hr.dto;

import com.tactive.erp.hr.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record LogAttendanceRequest(
        @NotNull Long employeeId,
        @NotNull LocalDate workDate,
        @NotNull AttendanceStatus status,
        @Size(max = 255) String remarks
) {
}
