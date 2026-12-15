package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.RelieveStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RelieveRequestResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        String employeeName,
        LocalDate lastWorkingDate,
        String reason,
        RelieveStatus status,
        BigDecimal fnfAmount,
        String remarks,
        LocalDateTime createdAt
) {
}
