import React, { useEffect, useMemo, useState } from 'react';
import { FileText, Home, LifeBuoy, Send } from 'lucide-react';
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
  Tabs,
} from '../components/UiPrimitives';

interface PageResponse<T> {
  items: T[];
}

interface EmployeeResponse {
  id: number;
  employeeCode: string;
  fullName: string;
  departmentName?: string;
}

type DocumentCategory = 'COMPANY_POLICY' | 'EMPLOYEE_DOC' | 'TRANSMITTAL' | 'ACCOMMODATION';
type SupportRequestType = 'ACCOMMODATION' | 'SUPPORT_SERVICE';

interface CompanyDocumentResponse {
  id: number;
  docCode: string;
  title: string;
  category: DocumentCategory;
  employeeId?: number | null;
  referenceUrl?: string | null;
  transmittedTo?: string | null;
  uploadedBy?: string | null;
  createdAt?: string;
}

interface SupportAccommodationResponse {
  id: number;
  employeeId: number;
  requestType: SupportRequestType;
  details: string;
  status: string;
  createdAt?: string;
}

/** Maps document categories to badge color variants. */
function docCategoryBadge(cat?: string): BadgeVariant {
  switch ((cat || '').toUpperCase()) {
    case 'COMPANY_POLICY':
      return 'indigo';
    case 'TRANSMITTAL':
      return 'blue';
    case 'ACCOMMODATION':
      return 'amber';
    default:
      return 'slate';
  }
}

/** Maps support/accommodation ticket statuses to badge color variants. */
function supportStatusBadge(status?: string): BadgeVariant {
  switch ((status || '').toUpperCase()) {
    case 'OPEN':
      return 'amber';
    case 'ASSIGNED':
      return 'indigo';
    case 'CLOSED':
      return 'green';
    default:
      return 'slate';
  }
}

/**
 * Admin, Documents & Camp Support page (Pillar 2).
 * Provides two tabs:
 * - `documents`: Register and browse company policies, employee documents, and transmittals.
 * - `support`: Submit and close employee accommodation or support service tickets.
 */
export const AdminDocsPage: React.FC = () => {
  const { user } = useAuth();
  const role = (user?.role ?? '').toUpperCase();
  // Only ADMIN and HR_ADMIN can register documents or close support tickets
  const canManageDocs = role === 'ADMIN' || role === 'HR_ADMIN';

  // Active tab, async state, and banner messages
  const [activeTab, setActiveTab] = useState<'documents' | 'support'>('documents');
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Loaded employees, company documents, and support/accommodation tickets
  const [employees, setEmployees] = useState<EmployeeResponse[]>([]);
  const [documents, setDocuments] = useState<CompanyDocumentResponse[]>([]);
  const [supportRequests, setSupportRequests] = useState<SupportAccommodationResponse[]>([]);

  // Document form
  const [docCode, setDocCode] = useState('');
  const [docTitle, setDocTitle] = useState('');
  const [docCategory, setDocCategory] = useState<DocumentCategory>('COMPANY_POLICY');
  const [docEmployeeId, setDocEmployeeId] = useState('');
  const [referenceUrl, setReferenceUrl] = useState('');
  const [transmittedTo, setTransmittedTo] = useState('');

  // Support / Accommodation form
  const [supEmployeeId, setSupEmployeeId] = useState('');
  const [supType, setSupType] = useState<SupportRequestType>('ACCOMMODATION');
  const [supDetails, setSupDetails] = useState('');

  // Fast employee lookup by ID for rendering names in document and ticket tables
  const employeeMap = useMemo(() => {
    const map = new Map<number, EmployeeResponse>();
    employees.forEach((e) => map.set(e.id, e));
    return map;
  }, [employees]);

  /** Loads employees, company documents, and support requests in parallel. */
  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [empPage, docs, supports] = await Promise.all([
        apiGet<PageResponse<EmployeeResponse>>('/api/v1/hr/employees?size=100'),
        apiGet<CompanyDocumentResponse[]>('/api/v1/hr-lifecycle/admin/documents'),
        apiGet<SupportAccommodationResponse[]>('/api/v1/hr-lifecycle/admin/support'),
      ]);
      setEmployees(empPage.items);
      setDocuments(docs);
      setSupportRequests(supports);

      if (empPage.items.length > 0 && !supEmployeeId) {
        setSupEmployeeId(String(empPage.items[0].id));
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load Admin & Docs data');
    } finally {
      setLoading(false);
    }
  };

  // Fetch initial Admin & Docs data on mount
  useEffect(() => {
    void loadData();
  }, []);

  /** Registers a new policy, employee document, or transmittal record. */
  const handleCreateDocument = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const created = await apiPost<CompanyDocumentResponse>(
        '/api/v1/hr-lifecycle/admin/documents',
        {
          docCode: docCode.trim(),
          title: docTitle.trim(),
          category: docCategory,
          employeeId: docEmployeeId ? Number(docEmployeeId) : null,
          referenceUrl: referenceUrl.trim() || null,
          transmittedTo: transmittedTo.trim() || null,
          uploadedBy: user?.fullName || user?.email || 'HR',
        }
      );
      setSuccess(`Document ${created.docCode} registered.`);
      setDocCode('');
      setDocTitle('');
      setDocEmployeeId('');
      setReferenceUrl('');
      setTransmittedTo('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to register document');
    } finally {
      setSubmitting(false);
    }
  };

  /** Submits a new accommodation or support service request for an employee. */
  const handleCreateSupport = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const created = await apiPost<SupportAccommodationResponse>(
        '/api/v1/hr-lifecycle/admin/support',
        {
          employeeId: Number(supEmployeeId),
          requestType: supType,
          details: supDetails.trim(),
        }
      );
      setSuccess(`Support request #${created.id} submitted.`);
      setSupDetails('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to submit support request');
    } finally {
      setSubmitting(false);
    }
  };

  /** Marks an open support/accommodation ticket as closed. */
  const handleCloseSupport = async (id: number) => {
    setError(null);
    setSuccess(null);
    try {
      await apiPost<SupportAccommodationResponse>(`/api/v1/hr-lifecycle/admin/support/${id}/close`);
      setSuccess(`Support request #${id} closed.`);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to close support request');
    }
  };

  const transmittalCount = documents.filter((d) => d.category === 'TRANSMITTAL').length;
  const openSupportCount = supportRequests.filter((s) => s.status !== 'CLOSED').length;
  const closedSupportCount = supportRequests.filter((s) => s.status === 'CLOSED').length;

  const docColumns: Column<CompanyDocumentResponse>[] = [
    { key: 'docCode', header: 'Doc Code' },
    { key: 'title', header: 'Title' },
    {
      key: 'category',
      header: 'Category',
      render: (d) => <Badge variant={docCategoryBadge(d.category)}>{d.category}</Badge>,
    },
    {
      key: 'employeeId',
      header: 'Employee',
      render: (d) => {
        if (!d.employeeId) return 'Company-wide';
        const emp = employeeMap.get(d.employeeId);
        return emp ? `${emp.employeeCode} — ${emp.fullName}` : `Emp #${d.employeeId}`;
      },
    },
    {
      key: 'transmittedTo',
      header: 'Transmitted To',
      render: (d) => d.transmittedTo || '—',
    },
    {
      key: 'referenceUrl',
      header: 'Reference',
      render: (d) =>
        d.referenceUrl ? (
          <a
            href={d.referenceUrl}
            target="_blank"
            rel="noreferrer"
            className="text-indigo-600 underline hover:text-indigo-800"
          >
            Open Link
          </a>
        ) : (
          '—'
        ),
    },
    { key: 'uploadedBy', header: 'Uploaded By' },
  ];

  const supportColumns: Column<SupportAccommodationResponse>[] = [
    { key: 'id', header: 'ID' },
    {
      key: 'employeeId',
      header: 'Employee',
      render: (s) => {
        const emp = employeeMap.get(s.employeeId);
        return emp ? `${emp.employeeCode} — ${emp.fullName}` : `Emp #${s.employeeId}`;
      },
    },
    {
      key: 'requestType',
      header: 'Type',
      render: (s) => (
        <Badge variant={s.requestType === 'ACCOMMODATION' ? 'indigo' : 'blue'}>
          {s.requestType}
        </Badge>
      ),
    },
    { key: 'details', header: 'Details' },
    {
      key: 'status',
      header: 'Status',
      render: (s) => <Badge variant={supportStatusBadge(s.status)}>{s.status}</Badge>,
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (s) =>
        canManageDocs && s.status !== 'CLOSED' ? (
          <Button size="sm" variant="success" onClick={() => void handleCloseSupport(s.id)}>
            Close
          </Button>
        ) : (
          <span className="text-xs text-slate-400">—</span>
        ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Admin, Documents & Camp Support"
        subtitle="Pillar 2: Manage company policies, employee documents, transmittals, and accommodation/support requests."
        actions={
          <Button variant="secondary" size="sm" onClick={() => void loadData()} loading={loading}>
            Refresh
          </Button>
        }
      />

      {error && <AlertBanner type="error" message={error} onClose={() => setError(null)} />}
      {success && <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />}

      <div className="mb-6 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total Documents"
          value={documents.length}
          hint="Policies & employee records"
          icon={<FileText className="h-5 w-5" />}
        />
        <StatCard
          label="Transmittals"
          value={transmittalCount}
          hint="Official document dispatches"
          icon={<Send className="h-5 w-5" />}
        />
        <StatCard
          label="Open Support / Camp"
          value={openSupportCount}
          hint="Pending accommodation & services"
          icon={<Home className="h-5 w-5" />}
        />
        <StatCard
          label="Resolved Requests"
          value={closedSupportCount}
          hint="Closed support tickets"
          icon={<LifeBuoy className="h-5 w-5" />}
        />
      </div>

      <Tabs
        tabs={[
          { id: 'documents', label: 'Documents & Transmittals' },
          { id: 'support', label: 'Accommodation & Support' },
        ]}
        activeTab={activeTab}
        onChange={(id) => setActiveTab(id as 'documents' | 'support')}
      />

      {activeTab === 'documents' && (
        <div className="space-y-6">
          {canManageDocs && (
            <Card title="Register Document / Transmittal" subtitle="Upload policy links, employee records, or transmittals">
              <form onSubmit={handleCreateDocument} className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
                <Input
                  label="Document Code"
                  placeholder="DOC-POL-001"
                  value={docCode}
                  onChange={(e) => setDocCode(e.target.value)}
                  required
                />
                <Input
                  label="Title"
                  placeholder="Site Safety & HSE Policy 2026"
                  value={docTitle}
                  onChange={(e) => setDocTitle(e.target.value)}
                  required
                />
                <Select
                  label="Category"
                  value={docCategory}
                  onChange={(e) => setDocCategory(e.target.value as DocumentCategory)}
                  options={[
                    { value: 'COMPANY_POLICY', label: 'Company Policy' },
                    { value: 'EMPLOYEE_DOC', label: 'Employee Document' },
                    { value: 'TRANSMITTAL', label: 'Transmittal' },
                    { value: 'ACCOMMODATION', label: 'Accommodation' },
                  ]}
                />
                <Select
                  label="Employee (Optional)"
                  value={docEmployeeId}
                  onChange={(e) => setDocEmployeeId(e.target.value)}
                  options={[
                    { value: '', label: 'Company-wide / None' },
                    ...employees.map((emp) => ({
                      value: String(emp.id),
                      label: `${emp.employeeCode} — ${emp.fullName}`,
                    })),
                  ]}
                />
                <Input
                  label="Transmitted To (Optional)"
                  placeholder="Site Camp A / Client"
                  value={transmittedTo}
                  onChange={(e) => setTransmittedTo(e.target.value)}
                />
                <Input
                  label="Reference URL (Optional)"
                  placeholder="https://docs.workpulse.local/..."
                  value={referenceUrl}
                  onChange={(e) => setReferenceUrl(e.target.value)}
                />
                <div className="sm:col-span-2 lg:col-span-3 flex justify-end">
                  <Button type="submit" loading={submitting}>
                    Register Document
                  </Button>
                </div>
              </form>
            </Card>
          )}

          <Card title="Document & Transmittal Registry">
            <DataTable
              columns={docColumns}
              data={documents}
              emptyMessage="No company documents or transmittals found."
            />
          </Card>
        </div>
      )}

      {activeTab === 'support' && (
        <div className="space-y-6">
          <Card title="New Support / Accommodation Request" subtitle="Request labor camp housing, transport, or admin support">
            <form onSubmit={handleCreateSupport} className="grid grid-cols-1 gap-4 sm:grid-cols-4">
              <Select
                label="Employee"
                value={supEmployeeId}
                onChange={(e) => setSupEmployeeId(e.target.value)}
                options={employees.map((emp) => ({
                  value: emp.id,
                  label: `${emp.employeeCode} — ${emp.fullName}`,
                }))}
                required
              />
              <Select
                label="Request Type"
                value={supType}
                onChange={(e) => setSupType(e.target.value as SupportRequestType)}
                options={[
                  { value: 'ACCOMMODATION', label: 'Accommodation' },
                  { value: 'SUPPORT_SERVICE', label: 'Support Service' },
                ]}
              />
              <Input
                label="Details"
                placeholder="Camp B room allocation / ID card renewal"
                value={supDetails}
                onChange={(e) => setSupDetails(e.target.value)}
                required
              />
              <div className="flex items-end">
                <Button type="submit" loading={submitting} className="w-full">
                  Submit Request
                </Button>
              </div>
            </form>
          </Card>

          <Card title="Support & Accommodation Tickets">
            <DataTable
              columns={supportColumns}
              data={supportRequests}
              emptyMessage="No support or accommodation requests found."
            />
          </Card>
        </div>
      )}
    </div>
  );
};

export default AdminDocsPage;
