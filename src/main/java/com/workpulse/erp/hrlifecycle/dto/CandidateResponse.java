package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.CandidateStage;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CandidateResponse(
        Long id,
        Long recruitmentRequestId,
        String requestCode,
        String fullName,
        String email,
        String phone,
        String skills,
        CandidateStage stage,
        BigDecimal offerSalary,
        String interviewNotes,
        Long hiredEmployeeId,
        LocalDateTime createdAt
) {
}
