package com.tactive.erp.hrlifecycle.dto;

import com.tactive.erp.hrlifecycle.entity.SupportRequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSupportRequest(
        @NotNull Long employeeId,
        @NotNull SupportRequestType requestType,
        @NotBlank @Size(max = 500) String details
) {
}
