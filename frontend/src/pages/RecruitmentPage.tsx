import React, { useEffect, useMemo, useState } from 'react';
import { Briefcase, UserCheck, UserPlus, Users } from 'lucide-react';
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

interface DepartmentResponse {
  id: number;
  code: string;
  name: string;
  active: boolean;
}

interface RecruitmentRequestResponse {
  id: number;
  requestCode: string;
  departmentId: number;
  departmentName?: string;
  positionTitle: string;
  headcount: number;
  status: string;
  requestedBy?: string;
  createdAt?: string;
}

type CandidateStage =
  | 'RESUME_BANK'
  | 'INTERVIEWING'
  | 'OFFERED'
  | 'VERIFIED'
  | 'JOINED'
  | 'REJECTED';

interface CandidateResponse {
  id: number;
  recruitmentRequestId: number;
  fullName: string;
  email: string;
  phone?: string;
  skills?: string;
  stage: CandidateStage;
  offerSalary?: number | null;
  interviewNotes?: string | null;
  hiredEmployeeId?: number | null;
  createdAt?: string;
}

const STAGE_OPTIONS: { value: CandidateStage; label: string }[] = [
  { value: 'RESUME_BANK', label: 'Resume Bank' },
  { value: 'INTERVIEWING', label: 'Interviewing' },
  { value: 'OFFERED', label: 'Offered' },
  { value: 'VERIFIED', label: 'Verified' },
  { value: 'JOINED', label: 'Joined (Auto-Hire)' },
  { value: 'REJECTED', label: 'Rejected' },
];

/** Maps recruitment request statuses and candidate pipeline stages to badge colors. */
function stageBadgeVariant(stage?: string): BadgeVariant {
  switch ((stage || '').toUpperCase()) {
    case 'JOINED':
      return 'green';
    case 'OFFERED':
    case 'VERIFIED':
      return 'indigo';
    case 'INTERVIEWING':
      return 'amber';
    case 'REJECTED':
      return 'red';
    case 'OPEN':
      return 'blue';
    case 'IN_PROGRESS':
      return 'amber';
    case 'CLOSED':
      return 'slate';
    default:
      return 'slate';
  }
}

/**
 * Recruitment & Onboarding page (Pillar 3).
 * Manages manpower requisitions (`requests` tab) and the candidate resume bank
 * & stage progression (`candidates` tab), including one-click auto-onboarding on `JOINED`.
 */
export const RecruitmentPage: React.FC = () => {
  const { user } = useAuth();
  const role = (user?.role ?? '').toUpperCase();
  // Only ADMIN and HR_ADMIN can create requisitions, add candidates, or advance stages
  const canManageRecruitment = role === 'ADMIN' || role === 'HR_ADMIN';

  // Active tab, async loading/submitting indicators, and alert banners
  const [activeTab, setActiveTab] = useState<'requests' | 'candidates'>('requests');
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Loaded departments, requisitions, candidates, and optional requisition filter
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [requests, setRequests] = useState<RecruitmentRequestResponse[]>([]);
  const [candidates, setCandidates] = useState<CandidateResponse[]>([]);
  const [filterRequestId, setFilterRequestId] = useState<string>('');

  // Create request form
  const [requestCode, setRequestCode] = useState('');
  const [departmentId, setDepartmentId] = useState('');
  const [positionTitle, setPositionTitle] = useState('');
  const [headcount, setHeadcount] = useState('1');

  // Create candidate form
  const [candRequestId, setCandRequestId] = useState('');
  const [candName, setCandName] = useState('');
  const [candEmail, setCandEmail] = useState('');
  const [candPhone, setCandPhone] = useState('');
  const [candSkills, setCandSkills] = useState('');

  // Advance candidate modal/panel state
  const [selectedCandidate, setSelectedCandidate] = useState<CandidateResponse | null>(null);
  const [nextStage, setNextStage] = useState<CandidateStage>('INTERVIEWING');
  const [offerSalary, setOfferSalary] = useState('');
  const [interviewNotes, setInterviewNotes] = useState('');

  // Lookup maps for resolving department names and requisition titles in table cells
  const deptMap = useMemo(() => {
    const map = new Map<number, string>();
    departments.forEach((d) => map.set(d.id, d.name));
    return map;
  }, [departments]);

  const requestMap = useMemo(() => {
    const map = new Map<number, RecruitmentRequestResponse>();
    requests.forEach((r) => map.set(r.id, r));
    return map;
  }, [requests]);

  /** Fetches departments, recruitment requests, and (optionally filtered) candidates. */
  const loadData = async (reqIdFilter?: string) => {
    setLoading(true);
    setError(null);
    try {
      const candUrl = reqIdFilter
        ? `/api/v1/hr-lifecycle/recruitment/candidates?requestId=${encodeURIComponent(reqIdFilter)}`
        : '/api/v1/hr-lifecycle/recruitment/candidates';

      const [depts, reqs, cands] = await Promise.all([
        apiGet<DepartmentResponse[]>('/api/v1/hr/departments'),
        apiGet<RecruitmentRequestResponse[]>('/api/v1/hr-lifecycle/recruitment/requests'),
        apiGet<CandidateResponse[]>(candUrl),
      ]);

      setDepartments(depts);
      setRequests(reqs);
      setCandidates(cands);

      if (depts.length > 0 && !departmentId) {
        setDepartmentId(String(depts[0].id));
      }
      if (reqs.length > 0 && !candRequestId) {
        setCandRequestId(String(reqs[0].id));
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load recruitment data');
    } finally {
      setLoading(false);
    }
  };

  // Load recruitment data on initial mount
  useEffect(() => {
    void loadData();
  }, []);

  /** Updates the requisition filter and reloads matching candidates. */
  const handleFilterChange = async (value: string) => {
    setFilterRequestId(value);
    await loadData(value || undefined);
  };

  /** Submits a new manpower recruitment request for a department. */
  const handleCreateRequest = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const created = await apiPost<RecruitmentRequestResponse>(
        '/api/v1/hr-lifecycle/recruitment/requests',
        {
          requestCode: requestCode.trim(),
          departmentId: Number(departmentId),
          positionTitle: positionTitle.trim(),
          headcount: Number(headcount) || 1,
          requestedBy: user?.fullName || user?.email || 'HR',
        }
      );
      setSuccess(`Recruitment request ${created.requestCode} created.`);
      setRequestCode('');
      setPositionTitle('');
      setHeadcount('1');
      await loadData(filterRequestId || undefined);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create recruitment request');
    } finally {
      setSubmitting(false);
    }
  };

  /** Adds a new applicant to the Resume Bank against a selected requisition. */
  const handleCreateCandidate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const created = await apiPost<CandidateResponse>(
        '/api/v1/hr-lifecycle/recruitment/candidates',
        {
          recruitmentRequestId: Number(candRequestId),
          fullName: candName.trim(),
          email: candEmail.trim(),
          phone: candPhone.trim(),
          skills: candSkills.trim(),
        }
      );
      setSuccess(`Candidate ${created.fullName} added to Resume Bank.`);
      setCandName('');
      setCandEmail('');
      setCandPhone('');
      setCandSkills('');
      await loadData(filterRequestId || undefined);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to add candidate');
    } finally {
      setSubmitting(false);
    }
  };

  /** Opens the stage-advancement panel with sensible next-stage defaults for the candidate. */
  const openAdvancePanel = (cand: CandidateResponse) => {
    setSelectedCandidate(cand);
    const defaultNext: CandidateStage =
      cand.stage === 'RESUME_BANK'
        ? 'INTERVIEWING'
        : cand.stage === 'INTERVIEWING'
          ? 'OFFERED'
          : cand.stage === 'OFFERED'
            ? 'VERIFIED'
            : cand.stage === 'VERIFIED'
              ? 'JOINED'
              : cand.stage;
    setNextStage(defaultNext);
    setOfferSalary(cand.offerSalary != null ? String(cand.offerSalary) : '');
    setInterviewNotes(cand.interviewNotes ?? '');
  };

  /** Advances a candidate to the target stage (auto-hiring if moved to `JOINED`). */
  const handleAdvanceCandidate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCandidate) return;
    setError(null);
    setSuccess(null);
    setSubmitting(true);
    try {
      const updated = await apiPost<CandidateResponse>(
        `/api/v1/hr-lifecycle/recruitment/candidates/${selectedCandidate.id}/advance`,
        {
          stage: nextStage,
          offerSalary: offerSalary.trim() ? Number(offerSalary) : null,
          interviewNotes: interviewNotes.trim() || null,
        }
      );
      setSuccess(
        updated.stage === 'JOINED' && updated.hiredEmployeeId
          ? `${updated.fullName} marked JOINED — Employee #${updated.hiredEmployeeId} automatically onboarded!`
          : `${updated.fullName} moved to ${updated.stage}.`
      );
      setSelectedCandidate(null);
      await loadData(filterRequestId || undefined);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to advance candidate stage');
    } finally {
      setSubmitting(false);
    }
  };

  const openRequestsCount = requests.filter((r) => r.status !== 'CLOSED').length;
  const interviewingCount = candidates.filter(
    (c) => c.stage === 'INTERVIEWING' || c.stage === 'OFFERED' || c.stage === 'VERIFIED'
  ).length;
  const joinedCount = candidates.filter((c) => c.stage === 'JOINED').length;

  const requestColumns: Column<RecruitmentRequestResponse>[] = [
    { key: 'requestCode', header: 'Code' },
    { key: 'positionTitle', header: 'Position' },
    {
      key: 'departmentId',
      header: 'Department',
      render: (r) => r.departmentName || deptMap.get(r.departmentId) || `Dept #${r.departmentId}`,
    },
    { key: 'headcount', header: 'Headcount' },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <Badge variant={stageBadgeVariant(r.status)}>{r.status}</Badge>,
    },
    {
      key: 'actions',
      header: 'Pipeline',
      render: (r) => (
        <Button
          size="sm"
          variant="secondary"
          onClick={() => {
            setActiveTab('candidates');
            void handleFilterChange(String(r.id));
          }}
        >
          View Candidates
        </Button>
      ),
    },
  ];

  const candidateColumns: Column<CandidateResponse>[] = [
    { key: 'fullName', header: 'Candidate' },
    {
      key: 'recruitmentRequestId',
      header: 'Requisition',
      render: (c) => {
        const req = requestMap.get(c.recruitmentRequestId);
        return req ? `${req.requestCode} — ${req.positionTitle}` : `Req #${c.recruitmentRequestId}`;
      },
    },
    {
      key: 'email',
      header: 'Contact',
      render: (c) => (
        <div className="text-xs">
          <div className="font-medium text-slate-800">{c.email}</div>
          {c.phone && <div className="text-slate-500">{c.phone}</div>}
        </div>
      ),
    },
    { key: 'skills', header: 'Skills' },
    {
      key: 'stage',
      header: 'Stage',
      render: (c) => <Badge variant={stageBadgeVariant(c.stage)}>{c.stage}</Badge>,
    },
    {
      key: 'offerSalary',
      header: 'Offer',
      render: (c) => (c.offerSalary != null ? Number(c.offerSalary).toLocaleString() : '—'),
    },
    {
      key: 'hiredEmployeeId',
      header: 'Employee ID',
      render: (c) =>
        c.hiredEmployeeId ? <Badge variant="green">EMP #{c.hiredEmployeeId}</Badge> : '—',
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (c) =>
        canManageRecruitment && c.stage !== 'JOINED' && c.stage !== 'REJECTED' ? (
          <Button size="sm" variant="primary" onClick={() => openAdvancePanel(c)}>
            Advance
          </Button>
        ) : (
          <span className="text-xs text-slate-400">—</span>
        ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Recruitment & Onboarding"
        subtitle="Pillar 3: Manage manpower requisitions, resume bank, interviews, offers, and one-click hiring."
        actions={
          <Button variant="secondary" size="sm" onClick={() => void loadData(filterRequestId || undefined)} loading={loading}>
            Refresh
          </Button>
        }
      />

      {error && <AlertBanner type="error" message={error} onClose={() => setError(null)} />}
      {success && <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />}

      <div className="mb-6 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Active Requisitions"
          value={openRequestsCount}
          hint={`${requests.length} total requests`}
          icon={<Briefcase className="h-5 w-5" />}
        />
        <StatCard
          label="Resume Bank"
          value={candidates.length}
          hint="Total tracked candidates"
          icon={<Users className="h-5 w-5" />}
        />
        <StatCard
          label="In Pipeline"
          value={interviewingCount}
          hint="Interviewing / Offered / Verified"
          icon={<UserPlus className="h-5 w-5" />}
        />
        <StatCard
          label="Joined Staff"
          value={joinedCount}
          hint="Auto-onboarded to Employees"
          icon={<UserCheck className="h-5 w-5" />}
        />
      </div>

      <Tabs
        tabs={[
          { id: 'requests', label: 'Recruitment Requests' },
          { id: 'candidates', label: 'Resume Bank & Pipeline' },
        ]}
        activeTab={activeTab}
        onChange={(id) => setActiveTab(id as 'requests' | 'candidates')}
      />

      {activeTab === 'requests' && (
        <div className="space-y-6">
          {canManageRecruitment && (
            <Card title="New Recruitment Request" subtitle="Raise a manpower requisition for a department">
              <form onSubmit={handleCreateRequest} className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
                <Input
                  label="Request Code"
                  placeholder="REQ-2026-01"
                  value={requestCode}
                  onChange={(e) => setRequestCode(e.target.value)}
                  required
                />
                <Select
                  label="Department"
                  value={departmentId}
                  onChange={(e) => setDepartmentId(e.target.value)}
                  options={departments.map((d) => ({ value: d.id, label: `${d.code} — ${d.name}` }))}
                  required
                />
                <Input
                  label="Position Title"
                  placeholder="Site Civil Engineer"
                  value={positionTitle}
                  onChange={(e) => setPositionTitle(e.target.value)}
                  required
                />
                <Input
                  label="Headcount"
                  type="number"
                  min={1}
                  value={headcount}
                  onChange={(e) => setHeadcount(e.target.value)}
                  required
                />
                <div className="flex items-end">
                  <Button type="submit" loading={submitting} className="w-full">
                    Create Request
                  </Button>
                </div>
              </form>
            </Card>
          )}

          <Card title="Manpower Requisitions" subtitle="Click View Candidates to inspect the hiring pipeline">
            <DataTable
              columns={requestColumns}
              data={requests}
              emptyMessage="No recruitment requests found."
            />
          </Card>
        </div>
      )}

      {activeTab === 'candidates' && (
        <div className="space-y-6">
          {canManageRecruitment && (
            <Card title="Add Candidate to Resume Bank" subtitle="Register an applicant against an open requisition">
              <form onSubmit={handleCreateCandidate} className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-6">
                <Select
                  label="Requisition"
                  value={candRequestId}
                  onChange={(e) => setCandRequestId(e.target.value)}
                  options={requests.map((r) => ({
                    value: r.id,
                    label: `${r.requestCode} — ${r.positionTitle}`,
                  }))}
                  required
                />
                <Input
                  label="Full Name"
                  placeholder="Aarav Kumar"
                  value={candName}
                  onChange={(e) => setCandName(e.target.value)}
                  required
                />
                <Input
                  label="Email"
                  type="email"
                  placeholder="aarav@example.com"
                  value={candEmail}
                  onChange={(e) => setCandEmail(e.target.value)}
                  required
                />
                <Input
                  label="Phone"
                  placeholder="+971 50 123 4567"
                  value={candPhone}
                  onChange={(e) => setCandPhone(e.target.value)}
                />
                <Input
                  label="Skills"
                  placeholder="AutoCAD, QA/QC, Concrete"
                  value={candSkills}
                  onChange={(e) => setCandSkills(e.target.value)}
                />
                <div className="flex items-end">
                  <Button type="submit" loading={submitting} className="w-full">
                    Add Candidate
                  </Button>
                </div>
              </form>
            </Card>
          )}

          {selectedCandidate && canManageRecruitment && (
            <Card
              title={`Advance Candidate: ${selectedCandidate.fullName}`}
              subtitle={`Current stage: ${selectedCandidate.stage}`}
              actions={
                <Button variant="ghost" size="sm" onClick={() => setSelectedCandidate(null)}>
                  Cancel
                </Button>
              }
            >
              <form onSubmit={handleAdvanceCandidate} className="grid grid-cols-1 gap-4 sm:grid-cols-4">
                <Select
                  label="Target Stage"
                  value={nextStage}
                  onChange={(e) => setNextStage(e.target.value as CandidateStage)}
                  options={STAGE_OPTIONS}
                />
                <Input
                  label="Offer Salary"
                  type="number"
                  step="0.01"
                  placeholder="Optional"
                  value={offerSalary}
                  onChange={(e) => setOfferSalary(e.target.value)}
                />
                <Input
                  label="Interview / HR Notes"
                  placeholder="Technical round passed..."
                  value={interviewNotes}
                  onChange={(e) => setInterviewNotes(e.target.value)}
                />
                <div className="flex items-end">
                  <Button type="submit" variant="success" loading={submitting} className="w-full">
                    Confirm Transition
                  </Button>
                </div>
              </form>
            </Card>
          )}

          <Card
            title="Candidate Pipeline"
            subtitle="Track candidates from Resume Bank through Interview, Offer, Verification, and Joining"
            actions={
              <div className="w-64">
                <Select
                  value={filterRequestId}
                  onChange={(e) => void handleFilterChange(e.target.value)}
                  options={[
                    { value: '', label: 'All Requisitions' },
                    ...requests.map((r) => ({
                      value: String(r.id),
                      label: `${r.requestCode} — ${r.positionTitle}`,
                    })),
                  ]}
                />
              </div>
            }
          >
            <DataTable
              columns={candidateColumns}
              data={candidates}
              emptyMessage="No candidates found in Resume Bank."
            />
          </Card>
        </div>
      )}
    </div>
  );
};

export default RecruitmentPage;
