package com.tactive.erp.hr.dto;

import com.tactive.erp.hr.entity.Employee;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
