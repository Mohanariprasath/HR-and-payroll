import React, { useEffect, useState } from 'react';
import { apiGet, apiPost } from '../api/client';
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

interface EmployeeOption {
  id: number;
  employeeCode: string;
  fullName: string;
}

interface LeaveTypeResponse {
  id: number;
  code: string;
  name: string;
  annualAllowance: number;
  paid: boolean;
  active: boolean;
}

interface HolidayResponse {
  id: number;
  holidayDate: string;
  name: string;
}

interface LeaveBalanceResponse {
  id: number;
  employeeId: number;
  employeeName: string;
  leaveTypeId: number;
  leaveTypeCode: string;
  leaveTypeName: string;
  leaveYear: number;
  allocatedDays: number;
  usedDays: number;
  remainingDays: number;
}

type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';

interface LeaveRequestResponse {
  id: number;
  employeeId: number;
  employeeName: string;
  leaveTypeId: number;
  leaveTypeCode: string;
  leaveTypeName: string;
  startDate: string;
  endDate: string;
  daysRequested: number;
  status: LeaveStatus;
  reason?: string;
  createdAt: string;
}

/**
 * Leave & Holidays management page.
 * Organizes workflows into three tabs:
 * - `requests`: Submit, approve/reject, and cancel employee leave requests.
 * - `balances`: Allocate and inspect per-employee annual leave balances.
 * - `config`: Configure leave types and company holiday calendar dates.
 */
export const LeavePage: React.FC = () => {
  // Tab navigation and async feedback state
  const [activeTab, setActiveTab] = useState('requests');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Domain datasets loaded from the leave & HR APIs
  const [employees, setEmployees] = useState<EmployeeOption[]>([]);
  const [leaveTypes, setLeaveTypes] = useState<LeaveTypeResponse[]>([]);
  const [holidays, setHolidays] = useState<HolidayResponse[]>([]);
  const [balances, setBalances] = useState<LeaveBalanceResponse[]>([]);
  const [requests, setRequests] = useState<LeaveRequestResponse[]>([]);

  // Leave type form
  const [ltCode, setLtCode] = useState('');
  const [ltName, setLtName] = useState('');
  const [ltAllowance, setLtAllowance] = useState('15');
  const [ltPaid, setLtPaid] = useState(true);

  // Holiday form
  const [holDate, setHolDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [holName, setHolName] = useState('');

  // Allocate balance form
  const [allocEmpId, setAllocEmpId] = useState('');
  const [allocTypeId, setAllocTypeId] = useState('');
  const [allocYear, setAllocYear] = useState(String(new Date().getFullYear()));
  const [allocDays, setAllocDays] = useState('10');

  // Submit request form
  const [reqEmpId, setReqEmpId] = useState('');
  const [reqTypeId, setReqTypeId] = useState('');
  const [reqStartDate, setReqStartDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [reqEndDate, setReqEndDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [reqReason, setReqReason] = useState('');

  /** Loads leave types, holidays, balances, requests, and employee options in parallel. */
  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [types, hols, bals, reqPage, empPage] = await Promise.all([
        apiGet<LeaveTypeResponse[]>('/api/v1/leave/types'),
        apiGet<HolidayResponse[]>('/api/v1/leave/holidays'),
        apiGet<LeaveBalanceResponse[]>('/api/v1/leave/balances'),
        apiGet<PageResponse<LeaveRequestResponse>>('/api/v1/leave/requests?size=100'),
        apiGet<PageResponse<EmployeeOption>>('/api/v1/hr/employees?size=100').catch(() => ({
          items: [],
          page: 0,
          size: 0,
          totalItems: 0,
          totalPages: 0,
        })),
      ]);
      setLeaveTypes(types);
      setHolidays(hols);
      setBalances(bals);
      setRequests(reqPage.items);
      setEmployees(empPage.items);

      if (types.length > 0) {
        const firstType = String(types[0].id);
        if (!allocTypeId) setAllocTypeId(firstType);
        if (!reqTypeId) setReqTypeId(firstType);
      }
      if (empPage.items.length > 0) {
        const firstEmp = String(empPage.items[0].id);
        if (!allocEmpId) setAllocEmpId(firstEmp);
        if (!reqEmpId) setReqEmpId(firstEmp);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load leave data');
    } finally {
      setLoading(false);
    }
  };

  // Fetch initial leave data on mount
  useEffect(() => {
    void loadData();
  }, []);

  /** Creates a new leave type (e.g. ANNUAL, SICK) and updates local state. */
  const handleCreateLeaveType = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await apiPost<LeaveTypeResponse>('/api/v1/leave/types', {
        code: ltCode.trim(),
        name: ltName.trim(),
        annualAllowance: Number(ltAllowance),
        paid: ltPaid,
      });
      setLeaveTypes((prev) => [...prev, created]);
      setLtCode('');
      setLtName('');
      if (!allocTypeId) setAllocTypeId(String(created.id));
      if (!reqTypeId) setReqTypeId(String(created.id));
      setSuccess(`Leave type ${created.code} created.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create leave type');
    }
  };

  /** Adds a public/company holiday to the holiday calendar. */
  const handleCreateHoliday = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await apiPost<HolidayResponse>('/api/v1/leave/holidays', {
        holidayDate: holDate,
        name: holName.trim(),
      });
      setHolidays((prev) => [...prev, created]);
      setHolName('');
      setSuccess(`Holiday "${created.name}" added.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create holiday');
    }
  };

  /** Allocates leave days to an employee for a given leave type and year. */
  const handleAllocateBalance = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiPost<LeaveBalanceResponse>('/api/v1/leave/balances/allocate', {
        employeeId: Number(allocEmpId),
        leaveTypeId: Number(allocTypeId),
        leaveYear: Number(allocYear),
        days: Number(allocDays),
      });
      setBalances((prev) => {
        const idx = prev.findIndex((b) => b.id === updated.id);
        return idx >= 0 ? prev.map((b) => (b.id === updated.id ? updated : b)) : [updated, ...prev];
      });
      setSuccess(`Allocated ${updated.allocatedDays} days of ${updated.leaveTypeCode} for ${updated.employeeName}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to allocate leave balance');
    }
  };

  /** Submits a new leave request for an employee. */
  const handleSubmitRequest = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await apiPost<LeaveRequestResponse>('/api/v1/leave/requests', {
        employeeId: Number(reqEmpId),
        leaveTypeId: Number(reqTypeId),
        startDate: reqStartDate,
        endDate: reqEndDate,
        reason: reqReason.trim() || undefined,
      });
      setRequests((prev) => [created, ...prev]);
      setReqReason('');
      setSuccess(`Leave request #${created.id} submitted (${created.daysRequested} days).`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to submit leave request');
    }
  };

  /** Approves or rejects a pending leave request and refreshes leave balances. */
  const handleDecide = async (id: number, decision: 'APPROVED' | 'REJECTED') => {
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiPost<LeaveRequestResponse>(`/api/v1/leave/requests/${id}/decide`, {
        decision,
        comments: decision === 'APPROVED' ? 'Approved via UI' : 'Rejected via UI',
      });
      setRequests((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      setSuccess(`Leave request #${id} ${decision.toLowerCase()}.`);
      const bals = await apiGet<LeaveBalanceResponse[]>('/api/v1/leave/balances');
      setBalances(bals);
    } catch (err) {
      setError(err instanceof Error ? err.message : `Failed to ${decision.toLowerCase()} leave request`);
    }
  };

  /** Cancels a pending or approved leave request and refreshes leave balances. */
  const handleCancel = async (id: number) => {
    setError(null);
    setSuccess(null);
    try {
      const updated = await apiPost<LeaveRequestResponse>(`/api/v1/leave/requests/${id}/cancel`);
      setRequests((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      setSuccess(`Leave request #${id} cancelled.`);
      const bals = await apiGet<LeaveBalanceResponse[]>('/api/v1/leave/balances');
      setBalances(bals);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to cancel leave request');
    }
  };

  const requestColumns: Column<LeaveRequestResponse>[] = [
    { key: 'id', header: 'ID' },
    { key: 'employeeName', header: 'Employee' },
    { key: 'leaveTypeCode', header: 'Type', render: (r) => `${r.leaveTypeCode} (${r.leaveTypeName})` },
    { key: 'startDate', header: 'Start' },
    { key: 'endDate', header: 'End' },
    { key: 'daysRequested', header: 'Days' },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <Badge variant={statusBadgeVariant(r.status)}>{r.status}</Badge>,
    },
    { key: 'reason', header: 'Reason', render: (r) => r.reason || '—' },
    {
      key: 'actions',
      header: 'Actions',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          {r.status === 'PENDING' && (
            <>
              <Button size="sm" variant="success" onClick={() => void handleDecide(r.id, 'APPROVED')}>
                Approve
              </Button>
              <Button size="sm" variant="danger" onClick={() => void handleDecide(r.id, 'REJECTED')}>
                Reject
              </Button>
            </>
          )}
          {(r.status === 'PENDING' || r.status === 'APPROVED') && (
            <Button size="sm" variant="secondary" onClick={() => void handleCancel(r.id)}>
              Cancel
            </Button>
          )}
        </div>
      ),
    },
  ];

  const balanceColumns: Column<LeaveBalanceResponse>[] = [
    { key: 'employeeName', header: 'Employee' },
    { key: 'leaveTypeCode', header: 'Leave Type', render: (r) => `${r.leaveTypeCode} — ${r.leaveTypeName}` },
    { key: 'leaveYear', header: 'Year' },
    { key: 'allocatedDays', header: 'Allocated' },
    { key: 'usedDays', header: 'Used' },
    { key: 'remainingDays', header: 'Remaining', render: (r) => <strong>{r.remainingDays}</strong> },
  ];

  const typeColumns: Column<LeaveTypeResponse>[] = [
    { key: 'code', header: 'Code' },
    { key: 'name', header: 'Name' },
    { key: 'annualAllowance', header: 'Annual Allowance' },
    {
      key: 'paid',
      header: 'Paid',
      render: (r) => <Badge variant={r.paid ? 'green' : 'amber'}>{r.paid ? 'PAID' : 'UNPAID'}</Badge>,
    },
  ];

  const holidayColumns: Column<HolidayResponse>[] = [
    { key: 'holidayDate', header: 'Date' },
    { key: 'name', header: 'Holiday Name' },
  ];

  const employeeSelectOptions =
    employees.length > 0
      ? employees.map((emp) => ({ value: emp.id, label: `${emp.employeeCode} — ${emp.fullName}` }))
      : [{ value: '', label: 'No employees found' }];

  const leaveTypeOptions =
    leaveTypes.length > 0
      ? leaveTypes.map((t) => ({ value: t.id, label: `${t.code} — ${t.name}` }))
      : [{ value: '', label: 'Create a leave type first' }];

  return (
    <div>
      <PageHeader
        title="Leave & Holidays"
        subtitle="Configure leave types, holiday calendars, allocate balances, and manage leave requests."
        actions={
          <Button variant="secondary" onClick={() => void loadData()} loading={loading}>
            Refresh
          </Button>
        }
      />

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />
      <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />

      <div className="mb-6 grid grid-cols-1 gap-4 sm:grid-cols-4">
        <StatCard label="Leave Types" value={leaveTypes.length} />
        <StatCard label="Holidays" value={holidays.length} />
        <StatCard label="Leave Balances" value={balances.length} />
        <StatCard label="Pending Requests" value={requests.filter((r) => r.status === 'PENDING').length} />
      </div>

      <Tabs
        tabs={[
          { id: 'requests', label: 'Leave Requests' },
          { id: 'balances', label: 'Leave Balances' },
          { id: 'config', label: 'Leave Types & Holidays' },
        ]}
        activeTab={activeTab}
        onChange={setActiveTab}
      />

      {activeTab === 'requests' && (
        <div className="space-y-6">
          <Card title="Submit Leave Request">
            <form onSubmit={handleSubmitRequest} className="grid grid-cols-1 gap-4 sm:grid-cols-5">
              <Select
                label="Employee"
                value={reqEmpId}
                onChange={(e) => setReqEmpId(e.target.value)}
                options={employeeSelectOptions}
                required
              />
              <Select
                label="Leave Type"
                value={reqTypeId}
                onChange={(e) => setReqTypeId(e.target.value)}
                options={leaveTypeOptions}
                required
              />
              <Input
                label="Start Date"
                type="date"
                value={reqStartDate}
                onChange={(e) => setReqStartDate(e.target.value)}
                required
              />
              <Input
                label="End Date"
                type="date"
                value={reqEndDate}
                onChange={(e) => setReqEndDate(e.target.value)}
                required
              />
              <Input
                label="Reason"
                value={reqReason}
                onChange={(e) => setReqReason(e.target.value)}
                placeholder="Family vacation"
              />
              <div className="sm:col-span-5">
                <Button type="submit" disabled={!reqEmpId || !reqTypeId}>
                  Submit Leave Request
                </Button>
              </div>
            </form>
          </Card>

          <Card title="Leave Requests">
            <DataTable columns={requestColumns} data={requests} emptyMessage="No leave requests found." />
          </Card>
        </div>
      )}

      {activeTab === 'balances' && (
        <div className="space-y-6">
          <Card title="Allocate Leave Balance">
            <form onSubmit={handleAllocateBalance} className="grid grid-cols-1 gap-4 sm:grid-cols-4">
              <Select
                label="Employee"
                value={allocEmpId}
                onChange={(e) => setAllocEmpId(e.target.value)}
                options={employeeSelectOptions}
                required
              />
              <Select
                label="Leave Type"
                value={allocTypeId}
                onChange={(e) => setAllocTypeId(e.target.value)}
                options={leaveTypeOptions}
                required
              />
              <Input
                label="Year"
                type="number"
                min={2000}
                value={allocYear}
                onChange={(e) => setAllocYear(e.target.value)}
                required
              />
              <Input
                label="Days"
                type="number"
                step="0.5"
                min="0"
                value={allocDays}
                onChange={(e) => setAllocDays(e.target.value)}
                required
              />
              <div className="sm:col-span-4">
                <Button type="submit" disabled={!allocEmpId || !allocTypeId}>
                  Allocate Balance
                </Button>
              </div>
            </form>
          </Card>

          <Card title="Employee Leave Balances">
            <DataTable columns={balanceColumns} data={balances} emptyMessage="No leave balances allocated." />
          </Card>
        </div>
      )}

      {activeTab === 'config' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <div className="space-y-6">
            <Card title="Create Leave Type">
              <form onSubmit={handleCreateLeaveType} className="space-y-3">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <Input
                    label="Code"
                    value={ltCode}
                    onChange={(e) => setLtCode(e.target.value)}
                    placeholder="ANNUAL"
                    required
                  />
                  <Input
                    label="Name"
                    value={ltName}
                    onChange={(e) => setLtName(e.target.value)}
                    placeholder="Annual Leave"
                    required
                  />
                  <Input
                    label="Annual Allowance"
                    type="number"
                    min={0}
                    value={ltAllowance}
                    onChange={(e) => setLtAllowance(e.target.value)}
                    required
                  />
                </div>
                <label className="flex items-center gap-2 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={ltPaid}
                    onChange={(e) => setLtPaid(e.target.checked)}
                    className="rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                  />
                  Paid Leave
                </label>
                <Button type="submit">Create Leave Type</Button>
              </form>
            </Card>

            <Card title="Leave Types">
              <DataTable columns={typeColumns} data={leaveTypes} emptyMessage="No leave types configured." />
            </Card>
          </div>

          <div className="space-y-6">
            <Card title="Add Holiday">
              <form onSubmit={handleCreateHoliday} className="space-y-3">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <Input
                    label="Holiday Date"
                    type="date"
                    value={holDate}
                    onChange={(e) => setHolDate(e.target.value)}
                    required
                  />
                  <Input
                    label="Holiday Name"
                    value={holName}
                    onChange={(e) => setHolName(e.target.value)}
                    placeholder="New Year's Day"
                    required
                  />
                </div>
                <Button type="submit">Add Holiday</Button>
              </form>
            </Card>

            <Card title="Holiday Calendar">
              <DataTable columns={holidayColumns} data={holidays} emptyMessage="No holidays added." />
            </Card>
          </div>
        </div>
      )}
    </div>
  );
};

export default LeavePage;

