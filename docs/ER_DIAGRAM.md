# WorkPulse ERP — Entity Relationship Diagram (V1–V11)

```mermaid
erDiagram
    users {
        bigint id PK
        varchar email UK
        varchar role
        boolean active
    }

    departments ||--o{ employees : has
    employees ||--|| salary_structures : has
    employees ||--o{ attendance_logs : logs
    payroll_runs ||--o{ payslips : generates
    employees ||--o{ payslips : receives

    leave_types ||--o{ leave_balances : allocates
    employees ||--o{ leave_balances : holds
    employees ||--o{ leave_requests : submits
    leave_types ||--o{ leave_requests : categorizes
    leave_requests ||--o{ approval_steps : tracks

    departments ||--o{ recruitment_requests : opens
    recruitment_requests ||--o{ candidates : receives
    employees ||--o{ company_documents : owns
    employees ||--o{ support_accommodations : requests
    employees ||--o{ relieve_requests : initiates
    relieve_requests ||--o{ department_nocs : requires

    warehouses ||--o{ inventory_stocks : stores
    products ||--o{ inventory_stocks : stocked_in
    warehouses ||--o{ stock_movements : records
    products ||--o{ stock_movements : moved
    warehouses ||--o{ stock_reservations : holds
    products ||--o{ stock_reservations : reserved
    warehouses ||--o{ reorder_rules : monitors
    products ||--o{ reorder_rules : threshold

    vendors ||--o{ purchase_orders : supplies
    warehouses ||--o{ purchase_orders : receives
    purchase_orders ||--o{ po_items : contains
    products ||--o{ po_items : ordered
    purchase_orders ||--o{ goods_receipts : fulfilled_by
    goods_receipts ||--o{ grn_items : details
    purchase_orders ||--o{ po_approvals : audited_by

    customers ||--o{ sales_orders : places
    warehouses ||--o{ sales_orders : fulfills
    sales_orders ||--o{ so_items : contains
    sales_orders ||--|| invoices : bills
    invoices ||--o{ payments : paid_by
    invoices ||--o{ credit_notes : adjusted_by

    asset_categories ||--o{ assets : classifies
    assets ||--o{ asset_assignments : assigned_via
    employees ||--o{ asset_assignments : holds
    assets ||--o{ maintenance_logs : serviced
    assets ||--o{ depreciation_records : depreciates

    expense_categories ||--o{ expense_reports : caps
    employees ||--o{ expense_reports : submits
    expense_reports ||--o{ expense_items : contains
    expense_reports ||--o{ expense_approvals : reviewed_by
    expense_reports ||--|| reimbursements : settled_by

    students ||--o{ enrollments : enrolls
    courses ||--o{ enrollments : accepts
    enrollments ||--o{ student_attendance : tracks
    enrollments ||--|| exam_results : graded
    students ||--o{ fee_invoices : billed

    projects ||--o{ wbs_cost_codes : structured_by
    projects ||--o{ boq_items : estimated_in
    wbs_cost_codes ||--o{ boq_items : budgeted_under
    projects ||--o{ project_cost_entries : tracks_cost
    projects ||--o{ site_progress_logs : logs_progress
    projects ||--o{ subcontractor_ra_bills : billed_by
    vendors ||--o{ subcontractor_ra_bills : submits
```
