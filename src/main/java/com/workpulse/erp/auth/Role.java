package com.workpulse.erp.auth;

/**
 * Application-wide RBAC roles covering all planned WorkPulse ERP modules
 * (Inventory, Procurement, Sales, Finance, HR/Payroll, Assets, and Education).
 */
public enum Role {
    ADMIN,
    INVENTORY_MANAGER,
    WAREHOUSE_STAFF,
    BUYER,
    PROCUREMENT_MANAGER,
    WAREHOUSE_RECEIVER,
    SALES_REP,
    SALES_MANAGER,
    FINANCE_OFFICER,
    HR_ADMIN,
    PAYROLL_OFFICER,
    MANAGER,
    ASSET_MANAGER,
    EMPLOYEE,
    STUDENT,
    FACULTY,
    REGISTRAR
}
