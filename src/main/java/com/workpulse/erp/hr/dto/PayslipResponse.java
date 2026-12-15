package com.workpulse.erp.hr.dto;

import com.workpulse.erp.hr.entity.Payslip;

import java.math.BigDecimal;

/**
 * API response representation of an employee's calculated payslip.
 */
public record PayslipResponse(
        Long id,
        Long payrollRunId,
        Long employeeId,
        String employeeCode,
        String employeeName,
        BigDecimal grossPay,
        BigDecimal unpaidDeduction,
        BigDecimal taxDeduction,
        BigDecimal netPay,
        int workingDays,
        BigDecimal unpaidDays
) {
    /**
     * Converts a {@link Payslip} entity into a {@link PayslipResponse} DTO.
     */
    public static PayslipResponse from(Payslip p) {
        return new PayslipResponse(
                p.getId(),
                p.getPayrollRun().getId(),
                p.getEmployee().getId(),
                p.getEmployee().getEmployeeCode(),
                p.getEmployee().getFullName(),
                p.getGrossPay(),
                p.getUnpaidDeduction(),
                p.getTaxDeduction(),
                p.getNetPay(),
                p.getWorkingDays(),
                p.getUnpaidDays()
        );
    }
}
