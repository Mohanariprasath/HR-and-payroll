package com.tactive.erp.hr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateSalaryStructureRequest(
        @NotNull @DecimalMin("0.00") BigDecimal basicSalary,
        @NotNull @DecimalMin("0.00") BigDecimal allowances,
        @NotNull @DecimalMin("0.00") BigDecimal taxDeduction,
        @NotNull LocalDate effectiveFrom
) {
}
