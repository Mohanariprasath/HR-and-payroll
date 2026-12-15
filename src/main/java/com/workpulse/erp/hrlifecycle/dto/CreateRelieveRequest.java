package com.workpulse.erp.hrlifecycle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateRelieveRequest(
        @NotNull Long employeeId,
        @NotNull LocalDate lastWorkingDate,
        @NotBlank @Size(max = 500) String reason,
        @Size(max = 500) String remarks
) {
}
