package com.workpulse.erp.hr.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * JPA entity representing an individual employee's calculated payslip for a {@link PayrollRun}.
 */
@Entity
@Table(name = "payslips")
public class Payslip extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "gross_pay", nullable = false, precision = 15, scale = 2)
    private BigDecimal grossPay;

    @Column(name = "unpaid_deduction", nullable = false, precision = 15, scale = 2)
    private BigDecimal unpaidDeduction;

    @Column(name = "tax_deduction", nullable = false, precision = 15, scale = 2)
    private BigDecimal taxDeduction;

    @Column(name = "net_pay", nullable = false, precision = 15, scale = 2)
    private BigDecimal netPay;

    @Column(name = "working_days", nullable = false)
    private int workingDays;

    @Column(name = "unpaid_days", nullable = false, precision = 5, scale = 2)
    private BigDecimal unpaidDays;

    /** Returns the primary key of this payslip. */
    public Long getId() {
        return id;
    }

    /** Returns the parent payroll run that generated this payslip. */
    public PayrollRun getPayrollRun() {
        return payrollRun;
    }

    /** Sets the parent payroll run that generated this payslip. */
    public void setPayrollRun(PayrollRun payrollRun) {
        this.payrollRun = payrollRun;
    }

    /** Returns the employee this payslip belongs to. */
    public Employee getEmployee() {
        return employee;
    }

    /** Sets the employee this payslip belongs to. */
    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    /** Returns the gross pay (basic salary plus allowances). */
    public BigDecimal getGrossPay() {
        return grossPay;
    }

    /** Sets the gross pay (basic salary plus allowances). */
    public void setGrossPay(BigDecimal grossPay) {
        this.grossPay = grossPay;
    }

    /** Returns the pro-rata deduction for unpaid leave and absences. */
    public BigDecimal getUnpaidDeduction() {
        return unpaidDeduction;
    }

    /** Sets the pro-rata deduction for unpaid leave and absences. */
    public void setUnpaidDeduction(BigDecimal unpaidDeduction) {
        this.unpaidDeduction = unpaidDeduction;
    }

    /** Returns the fixed tax deduction applied for this period. */
    public BigDecimal getTaxDeduction() {
        return taxDeduction;
    }

    /** Sets the fixed tax deduction applied for this period. */
    public void setTaxDeduction(BigDecimal taxDeduction) {
        this.taxDeduction = taxDeduction;
    }

    /** Returns the final net payout after deductions (floored at zero). */
    public BigDecimal getNetPay() {
        return netPay;
    }

    /** Sets the final net payout after deductions. */
    public void setNetPay(BigDecimal netPay) {
        this.netPay = netPay;
    }

    /** Returns the total calendar days in the pay period. */
    public int getWorkingDays() {
        return workingDays;
    }

    /** Sets the total calendar days in the pay period. */
    public void setWorkingDays(int workingDays) {
        this.workingDays = workingDays;
    }

    /** Returns the weighted count of unpaid days (e.g., 1.50 for one absent and one half-day). */
    public BigDecimal getUnpaidDays() {
        return unpaidDays;
    }

    /** Sets the weighted count of unpaid days. */
    public void setUnpaidDays(BigDecimal unpaidDays) {
        this.unpaidDays = unpaidDays;
    }
}
