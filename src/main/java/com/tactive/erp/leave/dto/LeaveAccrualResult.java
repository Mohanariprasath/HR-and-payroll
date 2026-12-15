package com.tactive.erp.leave.dto;

public record LeaveAccrualResult(
        int leaveYear,
        int employeesProcessed,
        int balancesCreated,
        int balancesSkipped
) {
}
