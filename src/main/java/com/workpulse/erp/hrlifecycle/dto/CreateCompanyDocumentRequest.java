package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.DocumentCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCompanyDocumentRequest(
        @NotBlank @Size(max = 50) String docCode,
        @NotBlank @Size(max = 200) String title,
        @NotNull DocumentCategory category,
        Long employeeId,
        @NotBlank @Size(max = 500) String referenceUrl,
        @Size(max = 200) String transmittedTo
) {
}
