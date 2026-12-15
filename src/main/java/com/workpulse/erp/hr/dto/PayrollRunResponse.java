package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.PayrollRun;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * API response representation of a completed monthly payroll run.
 */
public record PayrollRunResponse(
        Long id,
        int payYear,
        int payMonth,
        String status,
        int totalEmployees,
        BigDecimal totalNetPay,
        String runBy,
        LocalDateTime runAt
) {
    /**
     * Converts a {@link PayrollRun} entity into a {@link PayrollRunResponse} DTO.
     */
    public static PayrollRunResponse from(PayrollRun run) {
        return new PayrollRunResponse(
                run.getId(),
                run.getPayYear(),
                run.getPayMonth(),
                run.getStatus(),
                run.getTotalEmployees(),
                run.getTotalNetPay(),
                run.getRunBy(),
                run.getRunAt()
        );
    }
}
