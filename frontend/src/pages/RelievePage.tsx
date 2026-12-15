import React, { useEffect, useMemo, useState } from 'react';
import { CheckSquare, ClipboardCheck, ShieldCheck, UserX } from 'lucide-react';
import { apiGet, apiPost } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import {
  AlertBanner,
  Badge,
  BadgeVariant,
  Button,
  Card,
  Column,
  DataTable,
  Input,
  PageHeader,
  Select,
  StatCard,
} from '../components/UiPrimitives';

interface PageResponse<T> {
  items: T[];
}

interface EmployeeResponse {
  id: number;
  employeeCode: string;
  fullName: string;
  active: boolean;
}

interface RelieveRequestResponse {
  id: number;
  employeeId: number;
  lastWorkingDate: string;
  reason: string;
  status: string;
  fnfAmount?: number | null;
  remarks?: string | null;
  createdAt?: string;
}

interface DepartmentNocResponse {
  id: number;
  relieveRequestId: number;
  departmentName: string;
  cleared: boolean;
  clearedBy?: string | null;
  remarks?: string | null;
  clearedAt?: string | null;
}

/** Maps offboarding/relieve request statuses to badge color variants. */
function relieveStatusBadge(status?: string): BadgeVariant {
  switch ((status || '').toUpperCase()) {
    case 'INITIATED':
    case 'NOC_PENDING':
      return 'amber';
    case 'NOC_CLEARED':
      return 'indigo';
    case 'FNF_SETTLED':
    case 'RELIEVED':
      return 'green';
    default:
      return 'slate';
  }
}

/**
 * Relieve, NOC Clearances & Full & Final (F&F) Settlement page (Pillar 5).
 * Supports initiating employee offboarding, clearing HR/IT/Finance NOCs,
 * and settling F&F to mark the employee as relieved and inactive.
 */
export const RelievePage: React.FC = () => {
  const { user } = useAuth();
  const role = (user?.role ?? '').toUpperCase();
  // Role checks: Managers & Finance Officers can clear NOCs; only HR/Admins can settle F&F
  const canClearNoc =
    role === 'ADMIN' || role === 'HR_ADMIN' || role === 'MANAGER' || role === 'FINANCE_OFFICER';
  const canSettleFnf = role === 'ADMIN' || role === 'HR_ADMIN';

  // Async loading/submission flags and alert banner state
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Offboarding data, selected request for NOC/F&F panel, and per-NOC remarks map
  const [employees, setEmployees] = useState<EmployeeResponse[]>([]);
  const [requests, setRequests] = useState<RelieveRequestResponse[]>([]);
  const [selectedRequest, setSelectedRequest] = useState<RelieveRequestResponse | null>(null);
  const [nocs, setNocs] = useState<DepartmentNocResponse[]>([]);
  const [nocRemarks, setNocRemarks] = useState<Record<number, string>>({});

  // Initiate relieve form
  const [relEmployeeId, setRelEmployeeId] = useState('');
  const [lastWorkingDate, setLastWorkingDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [reason, setReason] = useState('');
  const [remarks, setRemarks] = useState('');

  // F&F settlement form
  const [fnfAmount, setFnfAmount] = useState('');
  const [fnfRemarks, setFnfRemarks] = useState('');

  // Lookup map and active-only employee list for the initiate-relieve dropdown
  const employeeMap = useMemo(() => {
    const map = new Map<number, EmployeeResponse>();
    employees.forEach((e) => map.set(e.id, e));
    return map;
  }, [employees]);

  const activeEmployees = useMemo(
    () => employees.filter((e) => e.active !== false),
    [employees]
  );

  /** Loads employees and relieve requests, refreshing NOCs if a request is selected. */
  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [empPage, relReqs] = await Promise.all([
        apiGet<PageResponse<EmployeeResponse>>('/api/v1/hr/employees?size=100'),
        apiGet<RelieveRequestResponse[]>('/api/v1/hr-lifecycle/relieve/requests'),
      ]);
      setEmployees(empPage.items);
      setRequests(relReqs);

      const activeList = empPage.items.filter((e) => e.active !== false);
      if (activeList.length > 0 && !relEmployeeId) {
        setRelEmployeeId(String(activeList[0].id));
      }

      if (selectedRequest) {
        const refreshed = relReqs.find((r) => r.id === selectedRequest.id) || null;
        setSelectedRequest(refreshed);
        if (refreshed) {
          const updatedNocs = await apiGet<DepartmentNocResponse[]>(
            `/api/v1/hr-lifecycle/relieve/requests/${refreshed.id}/nocs`
          );
          setNocs(updatedNocs);
        }
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load Relieve & F&F data');
    } finally {
      setLoading(false);
    }
  };

  // Fetch initial offboarding data on mount
  useEffect(() => {
    void loadData();
  }, []);

  /** Selects a relieve request and loads its department NOC clearance tasks. */
  const handleSelectRequest = async (req: RelieveRequestResponse) => {
    setSelectedRequest(req);
    setError(null);
    try {
      const list = await apiGet<DepartmentNocResponse[]>(
        `/api/v1/hr-lifecycle/relieve/requests/${req.id}/nocs`
      );
      setNocs(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load department NOCs');
    }
  };

  /** Initiates a new relieve request and opens its auto-generated NOC checklist. */
  const handleInitiateRelieve = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const created = await apiPost<RelieveRequestResponse>(
        '/api/v1/hr-lifecycle/relieve/requests',
        {
          employeeId: Number(relEmployeeId),
          lastWorkingDate,
          reason: reason.trim(),
          remarks: remarks.trim() || null,
        }
      );
      setSuccess(`Relieve request #${created.id} initiated with HR, IT & Assets, and Finance NOCs.`);
      setReason('');
      setRemarks('');
      await loadData();
      await handleSelectRequest(created);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to initiate relieve request');
    } finally {
      setSubmitting(false);
    }
  };

  /** Marks a specific department NOC as cleared with optional remarks. */
  const handleClearNoc = async (nocId: number) => {
    setError(null);
    setSuccess(null);
    try {
      await apiPost<DepartmentNocResponse>(
        `/api/v1/hr-lifecycle/relieve/nocs/${nocId}/clear`,
        { remarks: (nocRemarks[nocId] || 'Cleared').trim() }
      );
      setSuccess(`NOC #${nocId} cleared.`);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to clear NOC');
    }
  };

  /** Settles Full & Final pay for an NOC-cleared request and deactivates the employee. */
  const handleSettleFnf = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedRequest) return;
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const updated = await apiPost<RelieveRequestResponse>(
        `/api/v1/hr-lifecycle/relieve/requests/${selectedRequest.id}/settle-fnf`,
        {
          fnfAmount: Number(fnfAmount),
          remarks: fnfRemarks.trim() || 'F&F settled and employee relieved',
        }
      );
      setSuccess(`F&F settled for Request #${updated.id}. Employee marked inactive (${updated.status}).`);
      setFnfAmount('');
      setFnfRemarks('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to settle F&F');
    } finally {
      setSubmitting(false);
    }
  };

  const pendingNocCount = requests.filter(
    (r) => r.status === 'INITIATED' || r.status === 'NOC_PENDING'
  ).length;
  const nocClearedCount = requests.filter((r) => r.status === 'NOC_CLEARED').length;
  const relievedCount = requests.filter(
    (r) => r.status === 'FNF_SETTLED' || r.status === 'RELIEVED'
  ).length;

  const requestColumns: Column<RelieveRequestResponse>[] = [
    { key: 'id', header: 'ID' },
    {
      key: 'employeeId',
      header: 'Employee',
      render: (r) => {
        const emp = employeeMap.get(r.employeeId);
        return emp ? `${emp.employeeCode} — ${emp.fullName}` : `Emp #${r.employeeId}`;
      },
    },
    { key: 'lastWorkingDate', header: 'Last Working Date' },
    { key: 'reason', header: 'Reason' },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <Badge variant={relieveStatusBadge(r.status)}>{r.status}</Badge>,
    },
    {
      key: 'fnfAmount',
      header: 'F&F Amount',
      render: (r) => (r.fnfAmount != null ? Number(r.fnfAmount).toLocaleString() : '—'),
    },
    {
      key: 'actions',
      header: 'Clearance',
      render: (r) => (
        <Button size="sm" variant="secondary" onClick={() => void handleSelectRequest(r)}>
          Manage NOCs / F&F
        </Button>
      ),
    },
  ];

  const nocColumns: Column<DepartmentNocResponse>[] = [
    { key: 'departmentName', header: 'Department' },
    {
      key: 'cleared',
      header: 'Status',
      render: (n) => (
        <Badge variant={n.cleared ? 'green' : 'amber'}>
          {n.cleared ? 'CLEARED' : 'PENDING'}
        </Badge>
      ),
    },
    {
      key: 'clearedBy',
      header: 'Cleared By',
      render: (n) => n.clearedBy || '—',
    },
    {
      key: 'remarks',
      header: 'Remarks',
      render: (n) =>
        n.cleared ? (
          n.remarks || '—'
        ) : canClearNoc ? (
          <Input
            placeholder="Clearance remarks..."
            value={nocRemarks[n.id] ?? ''}
            onChange={(e) =>
              setNocRemarks((prev) => ({ ...prev, [n.id]: e.target.value }))
            }
          />
        ) : (
          'Pending clearance'
        ),
    },
    {
      key: 'actions',
      header: 'Action',
      render: (n) =>
        !n.cleared && canClearNoc ? (
          <Button size="sm" variant="primary" onClick={() => void handleClearNoc(n.id)}>
            Clear NOC
          </Button>
        ) : (
          <span className="text-xs text-slate-400">{n.cleared ? 'Done' : '—'}</span>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Relieve, NOC Clearances & F&F"
        subtitle="Pillar 5: Manage end-of-service offboarding, multi-department NOCs, and Full & Final settlement."
        actions={
          <Button variant="secondary" size="sm" onClick={() => void loadData()} loading={loading}>
            Refresh
          </Button>
        }
      />

      {error && <AlertBanner type="error" message={error} onClose={() => setError(null)} />}
      {success && <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total Offboarding"
          value={requests.length}
          hint="All relieve requests"
          icon={<UserX className="h-5 w-5" />}
        />
        <StatCard
          label="NOC Pending"
          value={pendingNocCount}
          hint="Awaiting HR / IT / Finance"
          icon={<ClipboardCheck className="h-5 w-5" />}
        />
        <StatCard
          label="NOC Cleared"
          value={nocClearedCount}
          hint="Ready for F&F settlement"
          icon={<CheckSquare className="h-5 w-5" />}
        />
        <StatCard
          label="Relieved"
          value={relievedCount}
          hint="F&F settled & deactivated"
          icon={<ShieldCheck className="h-5 w-5" />}
        />
      </div>

      <Card
        title="Initiate Relieve Request"
        subtitle="Auto-generates HR, IT & Assets, and Finance NOC clearance tasks"
      >
        <form onSubmit={handleInitiateRelieve} className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
          <Select
            label="Active Employee"
            value={relEmployeeId}
            onChange={(e) => setRelEmployeeId(e.target.value)}
            options={activeEmployees.map((emp) => ({
              value: emp.id,
              label: `${emp.employeeCode} — ${emp.fullName}`,
            }))}
            required
          />
          <Input
            label="Last Working Date"
            type="date"
            value={lastWorkingDate}
            onChange={(e) => setLastWorkingDate(e.target.value)}
            required
          />
          <Input
            label="Reason"
            placeholder="Resignation / Contract End"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            required
          />
          <Input
            label="Remarks"
            placeholder="Optional handover notes"
            value={remarks}
            onChange={(e) => setRemarks(e.target.value)}
          />
          <div className="flex items-end">
            <Button type="submit" loading={submitting} className="w-full" disabled={activeEmployees.length === 0}>
              Initiate Relieve
            </Button>
          </div>
        </form>
      </Card>

      <Card title="End of Service Requests">
        <DataTable
          columns={requestColumns}
          data={requests}
          emptyMessage="No relieve requests found."
        />
      </Card>

      {selectedRequest && (
        <Card
          title={`Clearance & F&F — Request #${selectedRequest.id}`}
          subtitle={`Status: ${selectedRequest.status} | Last Working Date: ${selectedRequest.lastWorkingDate}`}
          actions={
            <Button variant="ghost" size="sm" onClick={() => setSelectedRequest(null)}>
              Close Panel
            </Button>
          }
        >
          <div className="space-y-6">
            <DataTable
              columns={nocColumns}
              data={nocs}
              emptyMessage="No department NOCs found for this request."
            />

            {canSettleFnf && selectedRequest.status === 'NOC_CLEARED' && (
              <div className="rounded-lg border border-indigo-200 bg-indigo-50/50 p-4">
                <h3 className="mb-3 text-sm font-semibold text-indigo-950">
                  All NOCs Cleared — Settle Full & Final (F&F)
                </h3>
                <form onSubmit={handleSettleFnf} className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                  <Input
                    label="F&F Settlement Amount"
                    type="number"
                    step="0.01"
                    min="0"
                    placeholder="12500.00"
                    value={fnfAmount}
                    onChange={(e) => setFnfAmount(e.target.value)}
                    required
                  />
                  <Input
                    label="Settlement Remarks"
                    placeholder="Gratuity + leave encashment paid"
                    value={fnfRemarks}
                    onChange={(e) => setFnfRemarks(e.target.value)}
                  />
                  <div className="flex items-end">
                    <Button type="submit" variant="success" loading={submitting} className="w-full">
                      Settle F&F & Relieve
                    </Button>
                  </div>
                </form>
              </div>
            )}
          </div>
        </Card>
      )}
    </div>
  );
};

export default RelievePage;
