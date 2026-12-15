package com.workpulse.erp.hr.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Validated request payload specifying the year and month for a payroll run.
 */
public record RunPayrollRequest(
        @Min(2000) @Max(2100) int payYear,
        @Min(1) @Max(12) int payMonth
) {
}
