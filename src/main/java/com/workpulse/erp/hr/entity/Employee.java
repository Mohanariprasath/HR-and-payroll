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

import java.time.LocalDate;

/**
 * JPA entity representing an employee profile in the HR module.
 */
@Entity
@Table(name = "employees")
public class Employee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, unique = true, length = 50)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(nullable = false)
    private boolean active = true;

    /** Returns the primary key of this employee. */
    public Long getId() {
        return id;
    }

    /** Returns the unique employee code (e.g., EMP-001). */
    public String getEmployeeCode() {
        return employeeCode;
    }

    /** Sets the unique employee code. */
    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    /** Returns the employee's full name. */
    public String getFullName() {
        return fullName;
    }

    /** Sets the employee's full name. */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /** Returns the employee's unique email address. */
    public String getEmail() {
        return email;
    }

    /** Sets the employee's unique email address. */
    public void setEmail(String email) {
        this.email = email;
    }

    /** Returns the department to which this employee belongs. */
    public Department getDepartment() {
        return department;
    }

    /** Sets the department to which this employee belongs. */
    public void setDepartment(Department department) {
        this.department = department;
    }

    /** Returns the employee's job title or designation. */
    public String getDesignation() {
        return designation;
    }

    /** Sets the employee's job title or designation. */
    public void setDesignation(String designation) {
        this.designation = designation;
    }

    /** Returns the date the employee joined the organization. */
    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    /** Sets the date the employee joined the organization. */
    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    /** Returns whether the employee is currently active (included in payroll runs). */
    public boolean isActive() {
        return active;
    }

    /** Sets whether the employee is currently active. */
    public void setActive(boolean active) {
        this.active = active;
    }
}
