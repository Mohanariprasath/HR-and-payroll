package com.tactive.erp.hr.dto;

import com.tactive.erp.hr.entity.PayrollRun;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
