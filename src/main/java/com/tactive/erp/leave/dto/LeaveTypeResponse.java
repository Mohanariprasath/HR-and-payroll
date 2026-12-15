package com.tactive.erp.leave.dto;

import com.tactive.erp.leave.entity.LeaveType;

public record LeaveTypeResponse(
        Long id,
        String code,
        String name,
        int annualAllowance,
        boolean paid,
        boolean active
) {
    public static LeaveTypeResponse from(LeaveType leaveType) {
        return new LeaveTypeResponse(
                leaveType.getId(),
                leaveType.getCode(),
                leaveType.getName(),
                leaveType.getAnnualAllowance(),
                leaveType.isPaid(),
                leaveType.isActive()
        );
    }
}
