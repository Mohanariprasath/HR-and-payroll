package com.workpulse.erp.hrlifecycle.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCandidateRequest(
        @NotNull Long recruitmentRequestId,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @Size(max = 50) String phone,
        @Size(max = 500) String skills
) {
}
