package com.tactive.erp.leave.dto;

import com.tactive.erp.leave.entity.ApprovalDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecideLeaveRequest(
        @NotNull ApprovalDecision decision,
        @Size(max = 255) String comments
) {
}
