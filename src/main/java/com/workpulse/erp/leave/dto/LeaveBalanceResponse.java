package com.workpulse.erp.leave.dto;

import com.workpulse.erp.leave.entity.LeaveBalance;

import java.math.BigDecimal;

public record LeaveBalanceResponse(
        Long id,
        Long employeeId,
        String employeeName,
        Long leaveTypeId,
        String leaveTypeCode,
        String leaveTypeName,
        int leaveYear,
        BigDecimal allocatedDays,
        BigDecimal usedDays,
        BigDecimal remainingDays
) {
    public static LeaveBalanceResponse from(LeaveBalance balance) {
        return new LeaveBalanceResponse(
                balance.getId(),
                balance.getEmployee().getId(),
                balance.getEmployee().getFullName(),
                balance.getLeaveType().getId(),
                balance.getLeaveType().getCode(),
                balance.getLeaveType().getName(),
                balance.getLeaveYear(),
                balance.getAllocatedDays(),
                balance.getUsedDays(),
                balance.getRemainingDays()
        );
    }
}
