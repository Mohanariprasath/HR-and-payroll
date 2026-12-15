package com.workpulse.erp.hr.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * JPA entity defining an employee's monthly compensation components and tax deduction.
 * Each employee has at most one active salary structure (1-to-1).
 */
@Entity
@Table(name = "salary_structures")
public class SalaryStructure extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, unique = true)
    private Employee employee;

    @Column(name = "basic_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal basicSalary;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(name = "tax_deduction", nullable = false, precision = 15, scale = 2)
    private BigDecimal taxDeduction = BigDecimal.ZERO;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    /** Returns the primary key of this salary structure. */
    public Long getId() {
        return id;
    }

    /** Returns the employee this salary structure belongs to. */
    public Employee getEmployee() {
        return employee;
    }

    /** Sets the employee this salary structure belongs to. */
    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    /** Returns the base monthly salary amount. */
    public BigDecimal getBasicSalary() {
        return basicSalary;
    }

    /** Sets the base monthly salary amount. */
    public void setBasicSalary(BigDecimal basicSalary) {
        this.basicSalary = basicSalary;
    }

    /** Returns total monthly allowances added to basic salary. */
    public BigDecimal getAllowances() {
        return allowances;
    }

    /** Sets total monthly allowances added to basic salary. */
    public void setAllowances(BigDecimal allowances) {
        this.allowances = allowances;
    }

    /** Returns the fixed monthly tax deduction amount. */
    public BigDecimal getTaxDeduction() {
        return taxDeduction;
    }

    /** Sets the fixed monthly tax deduction amount. */
    public void setTaxDeduction(BigDecimal taxDeduction) {
        this.taxDeduction = taxDeduction;
    }

    /** Returns the date from which this salary structure takes effect. */
    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    /** Sets the date from which this salary structure takes effect. */
    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }
}
