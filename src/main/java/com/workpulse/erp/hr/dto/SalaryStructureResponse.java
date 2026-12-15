package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.SalaryStructure;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * API response representation of an employee's salary structure.
 */
public record SalaryStructureResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        BigDecimal basicSalary,
        BigDecimal allowances,
        BigDecimal taxDeduction,
        LocalDate effectiveFrom
) {
    /**
     * Converts a {@link SalaryStructure} entity into a {@link SalaryStructureResponse} DTO.
     */
    public static SalaryStructureResponse from(SalaryStructure s) {
        return new SalaryStructureResponse(
                s.getId(),
                s.getEmployee().getId(),
                s.getEmployee().getEmployeeCode(),
                s.getBasicSalary(),
                s.getAllowances(),
                s.getTaxDeduction(),
                s.getEffectiveFrom()
        );
    }
}
