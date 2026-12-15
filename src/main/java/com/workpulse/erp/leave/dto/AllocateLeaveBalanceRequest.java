package com.workpulse.erp.leave.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AllocateLeaveBalanceRequest(
        @NotNull Long employeeId,
        @NotNull Long leaveTypeId,
        @Min(2000) int leaveYear,
        @NotNull @DecimalMin("0.00") BigDecimal days
) {
}
