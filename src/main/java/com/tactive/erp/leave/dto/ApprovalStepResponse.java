package com.tactive.erp.leave.dto;

import com.tactive.erp.leave.entity.ApprovalDecision;
import com.tactive.erp.leave.entity.ApprovalStep;

import java.time.LocalDateTime;

public record ApprovalStepResponse(
        Long id,
        Long leaveRequestId,
        String approverEmail,
        ApprovalDecision decision,
        String comments,
        LocalDateTime decidedAt
) {
    public static ApprovalStepResponse from(ApprovalStep step) {
        return new ApprovalStepResponse(
                step.getId(),
                step.getLeaveRequest().getId(),
                step.getApproverEmail(),
                step.getDecision(),
                step.getComments(),
                step.getDecidedAt()
        );
    }
}
