package com.workpulse.erp.hr.entity;

/**
 * Supported daily attendance statuses used to track presence and compute unpaid payroll deductions.
 */
public enum AttendanceStatus {
    PRESENT,
    ABSENT,
    HALF_DAY,
    PAID_LEAVE,
    UNPAID_LEAVE
}
