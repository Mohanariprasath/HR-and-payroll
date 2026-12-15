package com.workpulse.erp.hr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Validated request payload for creating or updating an employee's salary structure.
 */
public record CreateSalaryStructureRequest(
        @NotNull @DecimalMin("0.00") BigDecimal basicSalary,
        @NotNull @DecimalMin("0.00") BigDecimal allowances,
        @NotNull @DecimalMin("0.00") BigDecimal taxDeduction,
        @NotNull LocalDate effectiveFrom
) {
}
