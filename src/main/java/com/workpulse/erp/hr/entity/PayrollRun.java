package com.workpulse.erp.hr.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JPA entity representing a monthly payroll execution batch and its aggregate totals.
 */
@Entity
@Table(name = "payroll_runs")
public class PayrollRun extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pay_year", nullable = false)
    private int payYear;

    @Column(name = "pay_month", nullable = false)
    private int payMonth;

    @Column(nullable = false, length = 30)
    private String status = "COMPLETED";

    @Column(name = "total_employees", nullable = false)
    private int totalEmployees;

    @Column(name = "total_net_pay", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalNetPay;

    @Column(name = "run_by", nullable = false, length = 150)
    private String runBy;

    @Column(name = "run_at", nullable = false)
    private LocalDateTime runAt;

    /** Returns the primary key of this payroll run. */
    public Long getId() {
        return id;
    }

    /** Returns the 4-digit calendar year of this payroll run. */
    public int getPayYear() {
        return payYear;
    }

    /** Sets the 4-digit calendar year of this payroll run. */
    public void setPayYear(int payYear) {
        this.payYear = payYear;
    }

    /** Returns the 1-12 calendar month of this payroll run. */
    public int getPayMonth() {
        return payMonth;
    }

    /** Sets the 1-12 calendar month of this payroll run. */
    public void setPayMonth(int payMonth) {
        this.payMonth = payMonth;
    }

    /** Returns the execution status (e.g., COMPLETED). */
    public String getStatus() {
        return status;
    }

    /** Sets the execution status. */
    public void setStatus(String status) {
        this.status = status;
    }

    /** Returns the count of employees who received a payslip in this run. */
    public int getTotalEmployees() {
        return totalEmployees;
    }

    /** Sets the count of employees who received a payslip in this run. */
    public void setTotalEmployees(int totalEmployees) {
        this.totalEmployees = totalEmployees;
    }

    /** Returns the sum of net pay across all payslips in this run. */
    public BigDecimal getTotalNetPay() {
        return totalNetPay;
    }

    /** Sets the sum of net pay across all payslips in this run. */
    public void setTotalNetPay(BigDecimal totalNetPay) {
        this.totalNetPay = totalNetPay;
    }

    /** Returns the email/identifier of the user who triggered this payroll run. */
    public String getRunBy() {
        return runBy;
    }

    /** Sets the email/identifier of the user who triggered this payroll run. */
    public void setRunBy(String runBy) {
        this.runBy = runBy;
    }

    /** Returns the timestamp when this payroll run was executed. */
    public LocalDateTime getRunAt() {
        return runAt;
    }

    /** Sets the timestamp when this payroll run was executed. */
    public void setRunAt(LocalDateTime runAt) {
        this.runAt = runAt;
    }
}
