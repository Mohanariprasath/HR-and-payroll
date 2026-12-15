package com.workpulse.erp.leave.dto;

public record LeaveAccrualResult(
        int leaveYear,
        int employeesProcessed,
        int balancesCreated,
        int balancesSkipped
) {
}
