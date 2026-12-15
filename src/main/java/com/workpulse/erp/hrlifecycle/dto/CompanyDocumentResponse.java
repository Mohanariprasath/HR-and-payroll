package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.DocumentCategory;

import java.time.LocalDateTime;

public record CompanyDocumentResponse(
        Long id,
        String docCode,
        String title,
        DocumentCategory category,
        Long employeeId,
        String employeeName,
        String referenceUrl,
        String transmittedTo,
        String uploadedBy,
        LocalDateTime createdAt
) {
}
