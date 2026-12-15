package com.tactive.erp.hr.dto;

import com.tactive.erp.hr.entity.SalaryStructure;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SalaryStructureResponse(
        Long id,
        Long employeeId,
        String employeeCode,
        BigDecimal basicSalary,
        BigDecimal allowances,
        BigDecimal taxDeduction,
        LocalDate effectiveFrom
) {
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
