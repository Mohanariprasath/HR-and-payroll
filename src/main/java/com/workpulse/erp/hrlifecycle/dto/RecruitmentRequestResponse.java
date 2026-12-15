package com.workpulse.erp.hrlifecycle.dto;

import com.workpulse.erp.hrlifecycle.entity.RecruitmentStatus;

import java.time.LocalDateTime;

public record RecruitmentRequestResponse(
        Long id,
        String requestCode,
        Long departmentId,
        String departmentName,
        String positionTitle,
        int headcount,
        RecruitmentStatus status,
        String requestedBy,
        LocalDateTime createdAt
) {
}
