package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.Department;

import java.time.LocalDateTime;

/**
 * API response representation of a department.
 */
public record DepartmentResponse(
        Long id,
        String code,
        String name,
        boolean active,
        LocalDateTime createdAt
) {
    /**
     * Converts a {@link Department} entity into a {@link DepartmentResponse} DTO.
     */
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
