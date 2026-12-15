package com.workpulse.erp.hrlifecycle.dto;

import java.time.LocalDateTime;

public record DepartmentNocResponse(
        Long id,
        Long relieveRequestId,
        String departmentName,
        boolean cleared,
        String clearedBy,
        String remarks,
        LocalDateTime clearedAt
) {
}
