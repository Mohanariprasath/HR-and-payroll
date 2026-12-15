package com.tactive.erp.hr.dto;

import com.tactive.erp.hr.entity.Department;

import java.time.LocalDateTime;

public record DepartmentResponse(
        Long id,
        String code,
        String name,
        boolean active,
        LocalDateTime createdAt
) {
    public static DepartmentResponse from(Department dept) {
        return new DepartmentResponse(
                dept.getId(),
                dept.getCode(),
                dept.getName(),
                dept.isActive(),
                dept.getCreatedAt()
        );
    }
}
