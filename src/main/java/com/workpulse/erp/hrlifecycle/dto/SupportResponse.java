package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.SupportRequestType;
import com.workpulse.erp.hrlifecycle.entity.SupportStatus;

import java.time.LocalDateTime;

public record SupportResponse(
        Long id,
        Long employeeId,
        String employeeName,
        SupportRequestType requestType,
        String details,
        SupportStatus status,
        LocalDateTime createdAt
) {
}
