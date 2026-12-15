package com.workpulse.erp.hrlifecycle.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRecruitmentRequest(
        @NotBlank @Size(max = 50) String requestCode,
        @NotNull Long departmentId,
        @NotBlank @Size(max = 150) String positionTitle,
        @Min(1) int headcount,
        @Size(max = 150) String requestedBy
) {
}
