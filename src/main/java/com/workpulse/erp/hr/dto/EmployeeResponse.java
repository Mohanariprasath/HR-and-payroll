package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.Employee;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * API response representation of an employee profile.
 */
public record EmployeeResponse(
        Long id,
        String employeeCode,
        String fullName,
        String email,
        Long departmentId,
        String departmentName,
        String designation,
        LocalDate joiningDate,
        boolean active,
        LocalDateTime createdAt
) {
    /**
     * Converts an {@link Employee} entity into an {@link EmployeeResponse} DTO.
     */
    public static EmployeeResponse from(Employee emp) {
        return new EmployeeResponse(
                emp.getId(),
                emp.getEmployeeCode(),
                emp.getFullName(),
                emp.getEmail(),
                emp.getDepartment().getId(),
                emp.getDepartment().getName(),
                emp.getDesignation(),
                emp.getJoiningDate(),
                emp.isActive(),
                emp.getCreatedAt()
        );
    }
}
