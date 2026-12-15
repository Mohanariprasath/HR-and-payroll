package com.workpulse.erp.leave.dto;

import com.workpulse.erp.leave.entity.LeaveRequest;
import com.workpulse.erp.leave.entity.LeaveStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveRequestResponse(
        Long id,
        Long employeeId,
        String employeeName,
        Long leaveTypeId,
        String leaveTypeCode,
        String leaveTypeName,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal daysRequested,
        LeaveStatus status,
        String reason,
        LocalDateTime createdAt
) {
    public static LeaveRequestResponse from(LeaveRequest request) {
        return new LeaveRequestResponse(
                request.getId(),
                request.getEmployee().getId(),
                request.getEmployee().getFullName(),
                request.getLeaveType().getId(),
                request.getLeaveType().getCode(),
                request.getLeaveType().getName(),
                request.getStartDate(),
                request.getEndDate(),
                request.getDaysRequested(),
                request.getStatus(),
                request.getReason(),
                request.getCreatedAt()
        );
    }
}
