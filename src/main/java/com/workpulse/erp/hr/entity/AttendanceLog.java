package com.workpulse.erp.hr.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * JPA entity representing a single employee's attendance status on a given work date.
 */
@Entity
@Table(name = "attendance_logs")
public class AttendanceLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AttendanceStatus status;

    @Column(length = 255)
    private String remarks;

    /** Returns the primary key of this attendance log. */
    public Long getId() {
        return id;
    }

    /** Returns the employee associated with this attendance log. */
    public Employee getEmployee() {
        return employee;
    }

    /** Sets the employee associated with this attendance log. */
    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    /** Returns the calendar date of this attendance entry. */
    public LocalDate getWorkDate() {
        return workDate;
    }

    /** Sets the calendar date of this attendance entry. */
    public void setWorkDate(LocalDate workDate) {
        this.workDate = workDate;
    }

    /** Returns the recorded attendance status (e.g., PRESENT, ABSENT, HALF_DAY). */
    public AttendanceStatus getStatus() {
        return status;
    }

    /** Sets the recorded attendance status. */
    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    /** Returns optional free-text remarks for this attendance entry. */
    public String getRemarks() {
        return remarks;
    }

    /** Sets optional free-text remarks for this attendance entry. */
    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
