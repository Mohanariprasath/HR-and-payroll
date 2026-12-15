package com.workpulse.erp.hr.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Validated request payload for onboarding a new employee.
 */
public record CreateEmployeeRequest(
        @NotBlank @Size(max = 50) String employeeCode,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotNull Long departmentId,
        @NotBlank @Size(max = 100) String designation,
        @NotNull LocalDate joiningDate
) {
}
