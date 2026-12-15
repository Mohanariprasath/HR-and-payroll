import React, { useEffect, useState } from 'react';
import { apiGet, apiPost } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import {
  AlertBanner,
  Badge,
  Button,
  Card,
  Column,
  DataTable,
  Input,
  PageHeader,
  Select,
  StatCard,
  statusBadgeVariant,
  Tabs,
} from '../components/UiPrimitives';

interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

interface DepartmentResponse {
  id: number;
  code: string;
  name: string;
  active: boolean;
  createdAt: string;
}

interface EmployeeResponse {
  id: number;
  employeeCode: string;
  fullName: string;
  email: string;
  departmentId: number;
  departmentName: string;
  designation: string;
  joiningDate: string;
  active: boolean;
  createdAt: string;
}

interface SalaryStructureResponse {
  id: number;
  employeeId: number;
  employeeCode: string;
  basicSalary: number;
  allowances: number;
  taxDeduction: number;
  effectiveFrom: string;
}

type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'HALF_DAY' | 'PAID_LEAVE' | 'UNPAID_LEAVE';

interface AttendanceLogResponse {
  id: number;
  employeeId: number;
  employeeCode: string;
  workDate: string;
  status: AttendanceStatus;
  remarks?: string;
}

interface PayrollRunResponse {
  id: number;
  payYear: number;
  payMonth: number;
  status: string;
  totalEmployees: number;
  totalNetPay: number;
  runBy: string;
  runAt: string;
}

interface PayslipResponse {
  id: number;
  payrollRunId: number;
  employeeId: number;
  employeeCode: string;
  employeeName: string;
  grossPay: number;
  unpaidDeduction: number;
  taxDeduction: number;
  netPay: number;
  workingDays: number;
  unpaidDays: number;
}

/** Identifies which HR & Payroll subsection to display. */
export type HrSection = 'org' | 'salary' | 'attendance' | 'payroll';

/** Page header titles and subtitles mapped by `HrSection`. */
const SECTION_META: Record<HrSection, { title: string; subtitle: string }> = {
  org: {
    title: 'Departments & Employees',
    subtitle: 'Manage company departments and employee directory.',
  },
  salary: {
    title: 'Salary Structures',
    subtitle: 'Configure basic salary, allowances, and tax deductions per employee.',
  },
  attendance: {
    title: 'Attendance Logs',
    subtitle: 'Track daily attendance across all departments.',
  },
  payroll: {
    title: 'Payroll & Payslips',
    subtitle: 'Run monthly period-locked payroll and inspect generated payslips.',
  },
};

/**
 * Core HR & Payroll workspace covering four sections:
 * - `org`: Department creation and employee directory.
 * - `salary`: Per-employee salary structure configuration.
 * - `attendance`: Daily attendance logging and history.
 * - `payroll`: Monthly payroll runs, payslip inspection, and PDF downloads.
 *
 * When `section` prop is provided (via route), renders that specific view; otherwise shows tabs.
 */
export const HrPayrollPage: React.FC<{ section?: HrSection }> = ({ section }) => {
  const { user } = useAuth();
  const role = (user?.role ?? '').toUpperCase();
  // Role checks: HR/Admins manage org & attendance; Payroll Officers can also execute payroll runs
  const canManageHr = role === 'ADMIN' || role === 'HR_ADMIN';
  const canRunPayroll = role === 'ADMIN' || role === 'HR_ADMIN' || role === 'PAYROLL_OFFICER';

  // Active tab (used when no `section` prop is forced) and UI feedback state
  const [activeTab, setActiveTab] = useState<HrSection>(section ?? 'org');
  const currentSection = section ?? activeTab;
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Loaded domain datasets from HR & Payroll endpoints
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [employees, setEmployees] = useState<EmployeeResponse[]>([]);
  const [attendanceLogs, setAttendanceLogs] = useState<AttendanceLogResponse[]>([]);
  const [payrollRuns, setPayrollRuns] = useState<PayrollRunResponse[]>([]);
  const [selectedRunId, setSelectedRunId] = useState<number | null>(null);
  const [payslips, setPayslips] = useState<PayslipResponse[]>([]);

  // Department form
  const [deptCode, setDeptCode] = useState('');
  const [deptName, setDeptName] = useState('');

  // Employee form
  const [empCode, setEmpCode] = useState('');
  const [empName, setEmpName] = useState('');
  const [empEmail, setEmpEmail] = useState('');
  const [empDeptId, setEmpDeptId] = useState('');
  const [empDesignation, setEmpDesignation] = useState('');
  const [empJoiningDate, setEmpJoiningDate] = useState(() => new Date().toISOString().slice(0, 10));

  // Salary structure form
  const [salEmployeeId, setSalEmployeeId] = useState('');
  const [basicSalary, setBasicSalary] = useState('');
  const [allowances, setAllowances] = useState('0');
  const [taxDeduction, setTaxDeduction] = useState('0');
  const [effectiveFrom, setEffectiveFrom] = useState(() => new Date().toISOString().slice(0, 10));
  const [currentSalary, setCurrentSalary] = useState<SalaryStructureResponse | null>(null);

  // Attendance form
  const [attEmployeeId, setAttEmployeeId] = useState('');
  const [attDate, setAttDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [attStatus, setAttStatus] = useState<AttendanceStatus>('PRESENT');
  const [attRemarks, setAttRemarks] = useState('');

  // Payroll form
  const now = new Date();
  const [payYear, setPayYear] = useState(String(now.getFullYear()));
  const [payMonth, setPayMonth] = useState(String(now.getMonth() + 1));

  /** Fetches departments, employees, attendance logs, and payroll runs in parallel. */
  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [depts, empPage, att, runs] = await Promise.all([
        apiGet<DepartmentResponse[]>('/api/v1/hr/departments'),
        apiGet<PageResponse<EmployeeResponse>>('/api/v1/hr/employees?size=100'),
        apiGet<AttendanceLogResponse[]>('/api/v1/hr/attendance'),
        apiGet<PayrollRunResponse[]>('/api/v1/hr/payroll/runs'),
      ]);
      setDepartments(depts);
      setEmployees(empPage.items);
      setAttendanceLogs(att);
      setPayrollRuns(runs);
      // Pre-select the first department and employee for form dropdowns if not yet chosen
      if (depts.length > 0 && !empDeptId) setEmpDeptId(String(depts[0].id));
      if (empPage.items.length > 0) {
        const firstId = String(empPage.items[0].id);
        if (!salEmployeeId) setSalEmployeeId(firstId);
        if (!attEmployeeId) setAttEmployeeId(firstId);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load HR & Payroll data');
    } finally {
      setLoading(false);
    }
  };

  // Load initial HR & Payroll data on mount
  useEffect(() => {
    void loadData();
  }, []);

  /** Loads the selected employee's existing salary structure into the form fields. */
  const handleLoadSalary = async (employeeId: string) => {
    setSalEmployeeId(employeeId);
    setCurrentSalary(null);
    if (!employeeId) return;
    try {
      const res = await apiGet<SalaryStructureResponse>(`/api/v1/hr/employees/${employeeId}/salary-structure`);
      setCurrentSalary(res);
      setBasicSalary(String(res.basicSalary));
      setAllowances(String(res.allowances));
      setTaxDeduction(String(res.taxDeduction));
      setEffectiveFrom(res.effectiveFrom);
    } catch {
      // Employee may not have a salary structure yet
      setCurrentSalary(null);
    }
  };

  /** Creates a new department and appends it to the local list. */
  const handleCreateDepartment = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await apiPost<DepartmentResponse>('/api/v1/hr/departments', {
        code: deptCode.trim(),
        name: deptName.trim(),
      });
      setDepartments((prev) => [...prev, created]);
      setDeptCode('');
      setDeptName('');
      if (!empDeptId) setEmpDeptId(String(created.id));
      setSuccess(`Department ${created.code} created.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create department');
    }
  };

  /** Registers a new employee under the selected department. */
  const handleCreateEmployee = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await apiPost<EmployeeResponse>('/api/v1/hr/employees', {
        employeeCode: empCode.trim(),
        fullName: empName.trim(),
        email: empEmail.trim(),
        departmentId: Number(empDeptId),
        designation: empDesignation.trim(),
        joiningDate: empJoiningDate,
      });
      setEmployees((prev) => [...prev, created]);
      setEmpCode('');
      setEmpName('');
      setEmpEmail('');
      setEmpDesignation('');
      setSuccess(`Employee ${created.fullName} (${created.employeeCode}) created.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create employee');
    }
  };

  /** Creates or updates the salary structure for the selected employee. */
  const handleSaveSalaryStructure = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const res = await apiPost<SalaryStructureResponse>(
        `/api/v1/hr/employees/${salEmployeeId}/salary-structure`,
        {
          basicSalary: Number(basicSalary),
          allowances: Number(allowances),
          taxDeduction: Number(taxDeduction),
          effectiveFrom,
        }
      );
      setCurrentSalary(res);
      setSuccess(`Salary structure saved for ${res.employeeCode}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save salary structure');
    }
  };

  /** Records a daily attendance entry for an employee. */
  const handleLogAttendance = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await apiPost<AttendanceLogResponse>('/api/v1/hr/attendance', {
        employeeId: Number(attEmployeeId),
        workDate: attDate,
        status: attStatus,
        remarks: attRemarks.trim() || undefined,
      });
      setAttendanceLogs((prev) => [created, ...prev]);
      setAttRemarks('');
      setSuccess(`Attendance logged for ${created.employeeCode} on ${created.workDate}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to log attendance');
    }
  };

  /** Triggers a monthly payroll run and immediately loads its generated payslips. */
  const handleRunPayroll = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const run = await apiPost<PayrollRunResponse>('/api/v1/hr/payroll/run', {
        payYear: Number(payYear),
        payMonth: Number(payMonth),
      });
      setPayrollRuns((prev) => [run, ...prev]);
      setSuccess(`Payroll run #${run.id} completed for ${run.payYear}-${String(run.payMonth).padStart(2, '0')}.`);
      await handleViewPayslips(run.id);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to run payroll');
    }
  };

  /** Fetches all payslips belonging to a specific payroll run. */
  const handleViewPayslips = async (runId: number) => {
    setError(null);
    setSelectedRunId(runId);
    try {
      const list = await apiGet<PayslipResponse[]>(`/api/v1/hr/payroll/runs/${runId}/payslips`);
      setPayslips(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load payslips');
    }
  };

  const deptColumns: Column<DepartmentResponse>[] = [
    { key: 'id', header: 'ID' },
    { key: 'code', header: 'Code' },
    { key: 'name', header: 'Name' },
    {
      key: 'active',
      header: 'Status',
      render: (r) => <Badge variant={r.active ? 'green' : 'slate'}>{r.active ? 'ACTIVE' : 'INACTIVE'}</Badge>,
    },
  ];

  const employeeColumns: Column<EmployeeResponse>[] = [
    { key: 'employeeCode', header: 'Code' },
    { key: 'fullName', header: 'Name' },
    { key: 'email', header: 'Email' },
    { key: 'departmentName', header: 'Department' },
    { key: 'designation', header: 'Designation' },
    { key: 'joiningDate', header: 'Joined' },
    {
      key: 'active',
      header: 'Status',
      render: (r) => <Badge variant={r.active ? 'green' : 'slate'}>{r.active ? 'ACTIVE' : 'INACTIVE'}</Badge>,
    },
  ];

  const attendanceColumns: Column<AttendanceLogResponse>[] = [
    { key: 'workDate', header: 'Date' },
    { key: 'employeeCode', header: 'Employee' },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <Badge variant={statusBadgeVariant(r.status)}>{r.status}</Badge>,
    },
    { key: 'remarks', header: 'Remarks', render: (r) => r.remarks || '—' },
  ];

  const payrollColumns: Column<PayrollRunResponse>[] = [
    { key: 'id', header: 'Run #' },
    {
      key: 'payYear',
      header: 'Period',
      render: (r) => `${r.payYear}-${String(r.payMonth).padStart(2, '0')}`,
    },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <Badge variant={statusBadgeVariant(r.status)}>{r.status}</Badge>,
    },
    { key: 'totalEmployees', header: 'Employees' },
    {
      key: 'totalNetPay',
      header: 'Total Net Pay',
      render: (r) => `$${Number(r.totalNetPay).toFixed(2)}`,
    },
    { key: 'runBy', header: 'Run By' },
    {
      key: 'actions',
      header: 'Payslips',
      render: (r) => (
        <Button size="sm" variant="secondary" onClick={() => void handleViewPayslips(r.id)}>
          View Payslips
        </Button>
      ),
    },
  ];

  const payslipColumns: Column<PayslipResponse>[] = [
    { key: 'employeeCode', header: 'Code' },
    { key: 'employeeName', header: 'Employee' },
    { key: 'workingDays', header: 'Working Days' },
    { key: 'unpaidDays', header: 'Unpaid Days' },
    { key: 'grossPay', header: 'Gross', render: (r) => `$${Number(r.grossPay).toFixed(2)}` },
    { key: 'unpaidDeduction', header: 'Unpaid Ded.', render: (r) => `$${Number(r.unpaidDeduction).toFixed(2)}` },
    { key: 'taxDeduction', header: 'Tax', render: (r) => `$${Number(r.taxDeduction).toFixed(2)}` },
    { key: 'netPay', header: 'Net Pay', render: (r) => <strong>${Number(r.netPay).toFixed(2)}</strong> },
    {
      key: 'pdf',
      header: 'PDF',
      render: (r) => (
        <Button size="sm" variant="secondary" onClick={() => void handleDownloadPdf(r.id, r.employeeCode)}>
          Download PDF
        </Button>
      ),
    },
  ];

  /**
   * Downloads a PDF payslip using the stored JWT bearer token,
   * converts the response to a Blob URL, and triggers a browser file download.
   */
  const handleDownloadPdf = async (payslipId: number, employeeCode: string) => {
    setError(null);
    try {
      const token = localStorage.getItem('workpulse_token');
      const res = await fetch(`/api/v1/hr/payslips/${payslipId}/pdf`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      if (!res.ok) {
        throw new Error(`Failed to download PDF (HTTP ${res.status})`);
      }
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `payslip-${employeeCode}-${payslipId}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to download PDF payslip');
    }
  };

  const meta = section
    ? SECTION_META[section]
    : {
        title: 'HR & Payroll',
        subtitle: 'Manage departments, employees, salary structures, attendance logs, and monthly payroll runs.',
      };

  return (
    <div>
      <PageHeader
        title={meta.title}
        subtitle={`${meta.subtitle} (Signed in as ${role || 'USER'})`}
        actions={
          <Button variant="secondary" onClick={() => void loadData()} loading={loading}>
            Refresh
          </Button>
        }
      />

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />
      <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />

      <div className="mb-6 grid grid-cols-1 gap-4 sm:grid-cols-4">
        <StatCard label="Departments" value={departments.length} />
        <StatCard label="Employees" value={employees.length} />
        <StatCard label="Attendance Logs" value={attendanceLogs.length} />
        <StatCard label="Payroll Runs" value={payrollRuns.length} />
      </div>

      {!section && (
        <Tabs
          tabs={[
            { id: 'org', label: 'Departments & Employees' },
            { id: 'salary', label: 'Salary Structure' },
            { id: 'attendance', label: 'Attendance' },
            { id: 'payroll', label: 'Payroll & Payslips' },
          ]}
          activeTab={activeTab}
          onChange={(t) => setActiveTab(t as HrSection)}
        />
      )}

      {currentSection === 'org' && (
        <div className="space-y-6">
          {canManageHr ? (
            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <Card title="Create Department">
                <form onSubmit={handleCreateDepartment} className="space-y-3">
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <Input
                      label="Department Code"
                      value={deptCode}
                      onChange={(e) => setDeptCode(e.target.value)}
                      placeholder="ENG"
                      required
                    />
                    <Input
                      label="Department Name"
                      value={deptName}
                      onChange={(e) => setDeptName(e.target.value)}
                      placeholder="Engineering"
                      required
                    />
                  </div>
                  <Button type="submit">Create Department</Button>
                </form>
              </Card>

              <Card title="Departments">
                <DataTable columns={deptColumns} data={departments} emptyMessage="No departments found." />
              </Card>
            </div>
          ) : (
            <Card title="Departments">
              <DataTable columns={deptColumns} data={departments} emptyMessage="No departments found." />
            </Card>
          )}

          {canManageHr && (
            <Card title="Add Employee">
            <form onSubmit={handleCreateEmployee} className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <Input
                label="Employee Code"
                value={empCode}
                onChange={(e) => setEmpCode(e.target.value)}
                placeholder="EMP-001"
                required
              />
              <Input
                label="Full Name"
                value={empName}
                onChange={(e) => setEmpName(e.target.value)}
                placeholder="Jane Doe"
                required
              />
              <Input
                label="Email"
                type="email"
                value={empEmail}
                onChange={(e) => setEmpEmail(e.target.value)}
                placeholder="jane@workpulse.io"
                required
              />
              <Select
                label="Department"
                value={empDeptId}
                onChange={(e) => setEmpDeptId(e.target.value)}
                options={
                  departments.length > 0
                    ? departments.map((d) => ({ value: d.id, label: `${d.code} — ${d.name}` }))
                    : [{ value: '', label: 'Create a department first' }]
                }
                required
              />
              <Input
                label="Designation"
                value={empDesignation}
                onChange={(e) => setEmpDesignation(e.target.value)}
                placeholder="Software Engineer"
                required
              />
              <Input
                label="Joining Date"
                type="date"
                value={empJoiningDate}
                onChange={(e) => setEmpJoiningDate(e.target.value)}
                required
              />
              <div className="sm:col-span-3">
                <Button type="submit" disabled={departments.length === 0}>
                  Create Employee
                </Button>
              </div>
            </form>
          </Card>
          )}

          <Card title="Employees Directory">
            <DataTable columns={employeeColumns} data={employees} emptyMessage="No employees found." />
          </Card>
        </div>
      )}

      {currentSection === 'salary' && (
        <Card
          title="Set Employee Salary Structure"
          subtitle={
            currentSalary
              ? `Current structure for ${currentSalary.employeeCode} (effective ${currentSalary.effectiveFrom})`
              : 'Select an employee to view or update their salary structure.'
          }
        >
          <form onSubmit={handleSaveSalaryStructure} className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
            <Select
              label="Employee"
              value={salEmployeeId}
              onChange={(e) => void handleLoadSalary(e.target.value)}
              options={
                employees.length > 0
                  ? employees.map((emp) => ({ value: emp.id, label: `${emp.employeeCode} — ${emp.fullName}` }))
                  : [{ value: '', label: 'No employees' }]
              }
              required
            />
            <Input
              label="Basic Salary"
              type="number"
              step="0.01"
              min="0"
              value={basicSalary}
              onChange={(e) => setBasicSalary(e.target.value)}
              placeholder="5000.00"
              required
            />
            <Input
              label="Allowances"
              type="number"
              step="0.01"
              min="0"
              value={allowances}
              onChange={(e) => setAllowances(e.target.value)}
              required
            />
            <Input
              label="Tax Deduction"
              type="number"
              step="0.01"
              min="0"
              value={taxDeduction}
              onChange={(e) => setTaxDeduction(e.target.value)}
              required
            />
            <Input
              label="Effective From"
              type="date"
              value={effectiveFrom}
              onChange={(e) => setEffectiveFrom(e.target.value)}
              required
            />
            <div className="sm:col-span-2 lg:col-span-5">
              <Button type="submit" disabled={!salEmployeeId}>
                Save Salary Structure
              </Button>
            </div>
          </form>
        </Card>
      )}

      {currentSection === 'attendance' && (
        <div className="space-y-6">
          {canManageHr && (
            <Card title="Log Attendance">
            <form onSubmit={handleLogAttendance} className="grid grid-cols-1 gap-4 sm:grid-cols-4">
              <Select
                label="Employee"
                value={attEmployeeId}
                onChange={(e) => setAttEmployeeId(e.target.value)}
                options={
                  employees.length > 0
                    ? employees.map((emp) => ({ value: emp.id, label: `${emp.employeeCode} — ${emp.fullName}` }))
                    : [{ value: '', label: 'No employees' }]
                }
                required
              />
              <Input
                label="Work Date"
                type="date"
                value={attDate}
                onChange={(e) => setAttDate(e.target.value)}
                required
              />
              <Select
                label="Status"
                value={attStatus}
                onChange={(e) => setAttStatus(e.target.value as AttendanceStatus)}
                options={[
                  { value: 'PRESENT', label: 'PRESENT' },
                  { value: 'ABSENT', label: 'ABSENT' },
                  { value: 'HALF_DAY', label: 'HALF_DAY' },
                  { value: 'PAID_LEAVE', label: 'PAID_LEAVE' },
                  { value: 'UNPAID_LEAVE', label: 'UNPAID_LEAVE' },
                ]}
              />
              <Input
                label="Remarks"
                value={attRemarks}
                onChange={(e) => setAttRemarks(e.target.value)}
                placeholder="Optional note"
              />
              <div className="sm:col-span-4">
                <Button type="submit" disabled={!attEmployeeId}>
                  Log Attendance
                </Button>
              </div>
            </form>
          </Card>
          )}

          <Card title="Attendance Logs">
            <DataTable columns={attendanceColumns} data={attendanceLogs} emptyMessage="No attendance logs recorded." />
          </Card>
        </div>
      )}

      {currentSection === 'payroll' && (
        <div className="space-y-6">
          {canRunPayroll && (
            <Card title="Run Monthly Payroll">
            <form onSubmit={handleRunPayroll} className="flex flex-wrap items-end gap-4">
              <div className="w-36">
                <Input
                  label="Year"
                  type="number"
                  min={2000}
                  max={2100}
                  value={payYear}
                  onChange={(e) => setPayYear(e.target.value)}
                  required
                />
              </div>
              <div className="w-36">
                <Input
                  label="Month (1-12)"
                  type="number"
                  min={1}
                  max={12}
                  value={payMonth}
                  onChange={(e) => setPayMonth(e.target.value)}
                  required
                />
              </div>
              <Button type="submit">Run Payroll</Button>
            </form>
          </Card>
          )}

          <Card title="Payroll Runs">
            <DataTable columns={payrollColumns} data={payrollRuns} emptyMessage="No payroll runs yet." />
          </Card>

          {selectedRunId !== null && (
            <Card title={`Payslips for Run #${selectedRunId}`}>
              <DataTable columns={payslipColumns} data={payslips} emptyMessage="No payslips in this run." />
            </Card>
          )}
        </div>
      )}
    </div>
  );
};

export default HrPayrollPage;

