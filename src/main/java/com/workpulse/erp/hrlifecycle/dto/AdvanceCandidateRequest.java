package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.CandidateStage;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AdvanceCandidateRequest(
        @NotNull CandidateStage stage,
        @Positive BigDecimal offerSalary,
        @Size(max = 1000) String interviewNotes
) {
}
