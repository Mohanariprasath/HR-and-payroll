import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Briefcase,
  Building2,
  CalendarOff,
  CheckCircle2,
  Clock,
  DollarSign,
  Layers,
  RefreshCw,
  TrendingUp,
  UserCheck,
  UserX,
  Users,
} from 'lucide-react';
import { apiGet } from '../api/client';
import { Badge, DataTable, Column, statusBadgeVariant } from '../components/UiPrimitives';

/** Generic paginated API wrapper returned by list endpoints. */
interface PageResponse<T> {
  items: T[];
  page?: number;
  size?: number;
  totalItems?: number;
  totalPages?: number;
}

interface DepartmentResponse {
  id: number;
  code: string;
  name: string;
  active: boolean;
  createdAt?: string;
}

interface EmployeeResponse {
  id: number;
  employeeCode: string;
  fullName: string;
  email: string;
  departmentId: number;
  departmentName?: string;
  designation?: string;
  joiningDate?: string;
  active: boolean;
  createdAt?: string;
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
  runBy?: string;
  runAt?: string;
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
  createdAt?: string;
}

interface RelieveRequestResponse {
  id: number;
  employeeId: number;
  lastWorkingDate: string;
  reason: string;
  status: string;
  fnfAmount?: number | null;
  createdAt?: string;
}

interface RecruitmentRequestResponse {
  id: number;
  requestCode: string;
  departmentId: number;
  departmentName?: string;
  positionTitle: string;
  headcount: number;
  status: string;
  createdAt?: string;
}

type DashboardTab = 'demographic' | 'absenteeism' | 'salary';

const DASHBOARD_TABS: { id: DashboardTab; label: string }[] = [
  { id: 'demographic', label: 'HR Employee Demographic Dashboard' },
  { id: 'absenteeism', label: 'Absenteeism Dashboard' },
  { id: 'salary', label: 'HR Salary Dashboard' },
];

const DONUT_PALETTE = [
  '#0b4a8b',
  '#f97316',
  '#0d9488',
  '#f59e0b',
  '#6366f1',
  '#ec4899',
  '#10b981',
  '#64748b',
];

const MONTH_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

/** Safely unwraps either a raw array or a `{ items: T[] }` paginated response. */
function unwrapList<T>(value: T[] | PageResponse<T> | null | undefined): T[] {
  if (!value) return [];
  if (Array.isArray(value)) return value;
  return Array.isArray(value.items) ? value.items : [];
}

/** Formats a numeric amount as compact currency (e.g. ₹1,25,000 or $125,000). */
function formatCurrency(amount: number): string {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(Number.isFinite(amount) ? amount : 0);
}

/** Formats large numbers for SVG chart Y-axis ticks (e.g. 120K, 1.5M). */
function formatCompactNumber(val: number): string {
  if (val >= 1_000_000) return `${(val / 1_000_000).toFixed(1)}M`;
  if (val >= 1_000) return `${Math.round(val / 1_000)}K`;
  return String(Math.round(val));
}

/** Formats `YYYY-MM` into `MMM YY` for chart X-axis labels. */
function formatYearMonth(ym: string): string {
  const [y, m] = ym.split('-');
  const monthIdx = Number(m) - 1;
  const label = MONTH_SHORT[monthIdx] ?? m;
  return `${label} ${y ? y.slice(-2) : ''}`.trim();
}

/**
 * Reusable KPI stat card with a right-side colored icon badge,
 * matching the crisp white card layout on `#f4f6f9`.
 */
const KpiCard: React.FC<{
  label: string;
  value: string | number;
  hint?: string;
  icon: React.ReactNode;
  badgeBgClass: string;
}> = ({ label, value, hint, icon, badgeBgClass }) => (
  <div className="flex items-center justify-between rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm transition-shadow hover:shadow-md">
    <div className="min-w-0 pr-3">
      <p className="truncate text-xs font-semibold uppercase tracking-wider text-slate-500">{label}</p>
      <p className="mt-2 truncate text-2xl font-bold text-slate-900">{value}</p>
      {hint && <p className="mt-1 truncate text-xs text-slate-500">{hint}</p>}
    </div>
    <div className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl ${badgeBgClass}`}>
      {icon}
    </div>
  </div>
);

/**
 * Reusable SVG Donut Chart component using `stroke-dasharray` / `stroke-dashoffset`.
 * Renders a centered total label and a structured side/bottom legend.
 */
interface DonutSegment {
  label: string;
  value: number;
  color: string;
  extra?: string;
}

const SvgDonutChart: React.FC<{
  segments: DonutSegment[];
  centerLabel: string;
  centerValue: string | number;
  emptyText?: string;
}> = ({ segments, centerLabel, centerValue, emptyText = 'No data available' }) => {
  const nonZero = segments.filter((s) => s.value > 0);
  const total = nonZero.reduce((sum, s) => sum + s.value, 0);

  if (total === 0) {
    return (
      <div className="flex h-56 items-center justify-center text-sm text-slate-400">{emptyText}</div>
    );
  }

  const radius = 58;
  const circumference = 2 * Math.PI * radius;
  let cumulative = 0;

  return (
    <div className="flex flex-col items-center gap-5 sm:flex-row sm:items-center">
      <div className="relative h-44 w-44 shrink-0">
        <svg viewBox="0 0 160 160" className="h-full w-full -rotate-90">
          <circle cx="80" cy="80" r={radius} fill="none" stroke="#f1f5f9" strokeWidth="22" />
          {nonZero.map((seg) => {
            const fraction = seg.value / total;
            const dashLength = fraction * circumference;
            const dashOffset = -cumulative * circumference;
            cumulative += fraction;
            return (
              <circle
                key={seg.label}
                cx="80"
                cy="80"
                r={radius}
                fill="none"
                stroke={seg.color}
                strokeWidth="22"
                strokeDasharray={`${dashLength} ${circumference - dashLength}`}
                strokeDashoffset={dashOffset}
                strokeLinecap="butt"
              >
                <title>{`${seg.label}: ${seg.value} (${Math.round(fraction * 100)}%)`}</title>
              </circle>
            );
          })}
        </svg>
        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
          <span className="text-[11px] font-medium uppercase tracking-wide text-slate-400">
            {centerLabel}
          </span>
          <span className="text-xl font-bold text-slate-900">{centerValue}</span>
        </div>
      </div>

      <div className="w-full flex-1 space-y-2 overflow-hidden">
        {nonZero.map((seg) => {
          const pct = Math.round((seg.value / total) * 100);
          return (
            <div key={seg.label} className="flex items-center justify-between gap-2 text-xs">
              <div className="flex min-w-0 items-center gap-2">
                <span
                  className="h-2.5 w-2.5 shrink-0 rounded-full"
                  style={{ backgroundColor: seg.color }}
                />
                <span className="truncate font-medium text-slate-700">{seg.label}</span>
              </div>
              <div className="shrink-0 text-right font-semibold text-slate-900">
                {seg.value} <span className="font-normal text-slate-400">({pct}%)</span>
                {seg.extra && <span className="ml-1.5 font-normal text-slate-500">{seg.extra}</span>}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

/**
 * Reusable SVG Vertical Bar + Trend Line Chart.
 * Renders proportional vertical bars, an overlaid trend polyline with markers,
 * horizontal gridlines, and formatted X/Y axis labels.
 */
interface BarTrendPoint {
  label: string;
  value: number;
}

const SvgBarTrendChart: React.FC<{
  data: BarTrendPoint[];
  barColor: string;
  lineColor: string;
  formatValue?: (v: number) => string;
  emptyText?: string;
}> = ({ data, barColor, lineColor, formatValue = (v) => String(v), emptyText = 'No trend data available' }) => {
  if (data.length === 0) {
    return (
      <div className="flex h-60 items-center justify-center text-sm text-slate-400">{emptyText}</div>
    );
  }

  const width = 560;
  const height = 230;
  const padLeft = 48;
  const padRight = 18;
  const padTop = 22;
  const padBottom = 36;
  const chartW = width - padLeft - padRight;
  const chartH = height - padTop - padBottom;

  const maxVal = Math.max(...data.map((d) => d.value), 1);
  const slotW = chartW / data.length;
  const barW = Math.min(34, Math.max(12, slotW * 0.52));

  const points = data.map((d, idx) => {
    const cx = padLeft + idx * slotW + slotW / 2;
    const barH = (d.value / maxVal) * chartH;
    const y = padTop + chartH - barH;
    return { ...d, cx, y, barH };
  });

  const polylinePoints = points.map((p) => `${p.cx},${p.y}`).join(' ');
  const gridTicks = [0, 0.25, 0.5, 0.75, 1];

  return (
    <div className="w-full overflow-x-auto">
      <svg viewBox={`0 0 ${width} ${height}`} className="h-60 w-full min-w-[420px]">
        {/* Horizontal Y-axis gridlines */}
        {gridTicks.map((t) => {
          const y = padTop + chartH - t * chartH;
          const tickVal = maxVal * t;
          return (
            <g key={t}>
              <line x1={padLeft} y1={y} x2={width - padRight} y2={y} stroke="#e2e8f0" strokeDasharray="3 3" />
              <text x={padLeft - 8} y={y + 4} textAnchor="end" className="fill-slate-400 text-[10px]">
                {formatCompactNumber(tickVal)}
              </text>
            </g>
          );
        })}

        {/* Vertical bars */}
        {points.map((p) => (
          <g key={p.label}>
            <rect
              x={p.cx - barW / 2}
              y={p.y}
              width={barW}
              height={Math.max(p.barH, 2)}
              rx="4"
              fill={barColor}
              opacity="0.88"
            >
              <title>{`${p.label}: ${formatValue(p.value)}`}</title>
            </rect>
            <text
              x={p.cx}
              y={height - 12}
              textAnchor="middle"
              className="fill-slate-500 text-[10px] font-medium"
            >
              {p.label}
            </text>
          </g>
        ))}

        {/* Overlaid trend line */}
        {points.length > 1 && (
          <polyline
            fill="none"
            stroke={lineColor}
            strokeWidth="2.5"
            strokeLinejoin="round"
            strokeLinecap="round"
            points={polylinePoints}
          />
        )}

        {/* Trend line data point markers and value labels */}
        {points.map((p) => (
          <g key={`${p.label}-pt`}>
            <circle cx={p.cx} cy={p.y} r="4" fill="#ffffff" stroke={lineColor} strokeWidth="2.5" />
            <text
              x={p.cx}
              y={Math.max(12, p.y - 8)}
              textAnchor="middle"
              className="fill-slate-700 text-[10px] font-semibold"
            >
              {formatCompactNumber(p.value)}
            </text>
          </g>
        ))}
      </svg>
    </div>
  );
};

/**
 * WorkPulse HR & Payroll Management Dashboard.
 *
 * Fetches live operational datasets in parallel via `Promise.allSettled` so any
 * role-restricted endpoint degrades gracefully without crashing the dashboard.
 * Organizes analytics into 3 orange-underlined tabs:
 * 1. **HR Employee Demographic Dashboard** (headcount KPIs, hiring trend, dept breakdown, status donut)
 * 2. **Absenteeism Dashboard** (attendance rate KPIs, status bar chart, leave-by-type donut, frequent absentees)
 * 3. **HR Salary Dashboard** (payroll KPIs, salary trend chart, dept headcount/payroll donut, recent runs)
 */
export const HrDashboardPage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<DashboardTab>('demographic');
  const [loading, setLoading] = useState(true);
  const [restrictedEndpoints, setRestrictedEndpoints] = useState<string[]>([]);

  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [employees, setEmployees] = useState<EmployeeResponse[]>([]);
  const [attendanceLogs, setAttendanceLogs] = useState<AttendanceLogResponse[]>([]);
  const [payrollRuns, setPayrollRuns] = useState<PayrollRunResponse[]>([]);
  const [leaveRequests, setLeaveRequests] = useState<LeaveRequestResponse[]>([]);
  const [relieveRequests, setRelieveRequests] = useState<RelieveRequestResponse[]>([]);
  const [recruitmentRequests, setRecruitmentRequests] = useState<RecruitmentRequestResponse[]>([]);

  /**
   * Fetches all 7 HR, Attendance, Leave, Lifecycle, and Payroll endpoints in parallel.
   * Uses `Promise.allSettled` so restricted endpoints for non-admin roles return empty arrays gracefully.
   */
  const loadDashboardData = useCallback(async () => {
    setLoading(true);
    const labels = [
      'Departments',
      'Employees',
      'Attendance',
      'Payroll Runs',
      'Leave Requests',
      'Relieve Requests',
      'Recruitment',
    ] as const;

    const results = await Promise.allSettled([
      apiGet<DepartmentResponse[]>('/api/v1/hr/departments'),
      apiGet<PageResponse<EmployeeResponse>>('/api/v1/hr/employees?size=200'),
      apiGet<AttendanceLogResponse[]>('/api/v1/hr/attendance'),
      apiGet<PayrollRunResponse[]>('/api/v1/hr/payroll/runs'),
      apiGet<PageResponse<LeaveRequestResponse>>('/api/v1/leave/requests?size=200'),
      apiGet<RelieveRequestResponse[]>('/api/v1/hr-lifecycle/relieve/requests'),
      apiGet<RecruitmentRequestResponse[]>('/api/v1/hr-lifecycle/recruitment/requests'),
    ]);

    const restricted: string[] = [];
    results.forEach((res, idx) => {
      if (res.status === 'rejected') {
        restricted.push(labels[idx]);
      }
    });

    setRestrictedEndpoints(restricted);
    setDepartments(results[0].status === 'fulfilled' ? unwrapList(results[0].value) : []);
    setEmployees(results[1].status === 'fulfilled' ? unwrapList(results[1].value) : []);
    setAttendanceLogs(results[2].status === 'fulfilled' ? unwrapList(results[2].value) : []);
    setPayrollRuns(results[3].status === 'fulfilled' ? unwrapList(results[3].value) : []);
    setLeaveRequests(results[4].status === 'fulfilled' ? unwrapList(results[4].value) : []);
    setRelieveRequests(results[5].status === 'fulfilled' ? unwrapList(results[5].value) : []);
    setRecruitmentRequests(results[6].status === 'fulfilled' ? unwrapList(results[6].value) : []);
    setLoading(false);
  }, []);

  useEffect(() => {
    loadDashboardData();
  }, [loadDashboardData]);

  // Fast lookup maps for resolving employee and department names across tabs
  const employeeMap = useMemo(() => {
    const map = new Map<number, EmployeeResponse>();
    employees.forEach((emp) => map.set(emp.id, emp));
    return map;
  }, [employees]);

  const deptNameMap = useMemo(() => {
    const map = new Map<number, string>();
    departments.forEach((d) => map.set(d.id, d.name));
    return map;
  }, [departments]);

  // =========================================================================
  // TAB 1 COMPUTATIONS: HR Employee Demographic Dashboard
  // =========================================================================
  const totalEmployees = employees.length;
  const activeEmployees = useMemo(() => employees.filter((e) => e.active !== false), [employees]);
  const inactiveEmployees = useMemo(() => employees.filter((e) => e.active === false), [employees]);

  // Employees currently in offboarding (not yet settled/relieved) vs already inactive
  const offboardingInProgressCount = useMemo(
    () =>
      relieveRequests.filter((r) => {
        const s = (r.status || '').toUpperCase();
        return s !== 'FNF_SETTLED' && s !== 'RELIEVED';
      }).length,
    [relieveRequests],
  );

  const openRecruitmentReqs = useMemo(
    () => recruitmentRequests.filter((r) => (r.status || '').toUpperCase() !== 'CLOSED'),
    [recruitmentRequests],
  );
  const openHeadcount = useMemo(
    () => openRecruitmentReqs.reduce((sum, r) => sum + (Number(r.headcount) || 0), 0),
    [openRecruitmentReqs],
  );

  /**
   * Employee Trend: groups employees by `joiningDate` month (`YYYY-MM`),
   * sorted chronologically (up to last 12 months) for the vertical bar + trend line SVG.
   */
  const employeeTrendData = useMemo<BarTrendPoint[]>(() => {
    const counts = new Map<string, number>();
    employees.forEach((emp) => {
      const ym = (emp.joiningDate || emp.createdAt || '').slice(0, 7);
      if (/^\d{4}-\d{2}$/.test(ym)) {
        counts.set(ym, (counts.get(ym) ?? 0) + 1);
      }
    });
    return Array.from(counts.entries())
      .sort(([a], [b]) => a.localeCompare(b))
      .slice(-12)
      .map(([ym, count]) => ({ label: formatYearMonth(ym), value: count }));
  }, [employees]);

  /**
   * No. of Employees by Department: counts employees per department,
   * sorted descending for the horizontal teal bar chart.
   */
  const employeesByDept = useMemo(() => {
    const counts = new Map<string, number>();
    departments.forEach((d) => counts.set(d.name, 0));
    employees.forEach((emp) => {
      const name = emp.departmentName || deptNameMap.get(emp.departmentId) || 'Unassigned';
      counts.set(name, (counts.get(name) ?? 0) + 1);
    });
    return Array.from(counts.entries())
      .map(([name, count]) => ({ name, count }))
      .filter((d) => d.count > 0 || departments.length <= 8)
      .sort((a, b) => b.count - a.count);
  }, [departments, employees, deptNameMap]);

  /**
   * Workforce Status Breakdown: splits workforce into Active Staff,
   * Offboarding (in-progress relieve requests), and Relieved / Inactive.
   */
  const workforceStatusSegments = useMemo<DonutSegment[]>(() => {
    const activeClean = Math.max(0, activeEmployees.length - offboardingInProgressCount);
    return [
      { label: 'Active Staff', value: activeClean, color: '#10b981' },
      { label: 'Offboarding', value: offboardingInProgressCount, color: '#f59e0b' },
      { label: 'Relieved / Inactive', value: inactiveEmployees.length, color: '#ef4444' },
    ];
  }, [activeEmployees.length, offboardingInProgressCount, inactiveEmployees.length]);

  // =========================================================================
  // TAB 2 COMPUTATIONS: Absenteeism Dashboard
  // =========================================================================
  const attendanceStats = useMemo(() => {
    const counts: Record<AttendanceStatus, number> = {
      PRESENT: 0,
      ABSENT: 0,
      HALF_DAY: 0,
      PAID_LEAVE: 0,
      UNPAID_LEAVE: 0,
    };
    attendanceLogs.forEach((log) => {
      if (log.status in counts) {
        counts[log.status] += 1;
      }
    });
    const total = attendanceLogs.length;
    // Attendance Rate % = (PRESENT + 0.5 * HALF_DAY + PAID_LEAVE) / total logs * 100
    const effectivePresent = counts.PRESENT + counts.HALF_DAY * 0.5 + counts.PAID_LEAVE;
    const ratePct = total > 0 ? Math.round((effectivePresent / total) * 1000) / 10 : 0;
    const unpaidAbsentDays = counts.ABSENT + counts.UNPAID_LEAVE;
    return { counts, total, ratePct, unpaidAbsentDays };
  }, [attendanceLogs]);

  const pendingLeaveCount = useMemo(
    () => leaveRequests.filter((r) => (r.status || '').toUpperCase() === 'PENDING').length,
    [leaveRequests],
  );

  /**
   * Leave by Types: aggregates `leaveRequests` by `leaveTypeName` (summing `daysRequested`)
   * for the Absenteeism donut chart.
   */
  const leaveByTypeSegments = useMemo<DonutSegment[]>(() => {
    const byType = new Map<string, number>();
    leaveRequests.forEach((req) => {
      const label = req.leaveTypeName || req.leaveTypeCode || 'Other';
      const days = Number(req.daysRequested) || 1;
      byType.set(label, (byType.get(label) ?? 0) + days);
    });
    return Array.from(byType.entries())
      .sort((a, b) => b[1] - a[1])
      .map(([label, value], idx) => ({
        label,
        value,
        color: DONUT_PALETTE[idx % DONUT_PALETTE.length],
        extra: 'days',
      }));
  }, [leaveRequests]);

  interface FrequentAbsentRow {
    employeeId: number;
    employeeCode: string;
    fullName: string;
    departmentName: string;
    absentDays: number;
    unpaidLeaveDays: number;
    halfDays: number;
    totalUnpaidScore: number;
  }

  /**
   * Frequently Absent / Unpaid Employees: aggregates ABSENT, UNPAID_LEAVE, and HALF_DAY
   * logs per employee and ranks highest-impact employees first.
   */
  const frequentAbsentRows = useMemo<FrequentAbsentRow[]>(() => {
    const map = new Map<number, FrequentAbsentRow>();
    attendanceLogs.forEach((log) => {
      if (log.status !== 'ABSENT' && log.status !== 'UNPAID_LEAVE' && log.status !== 'HALF_DAY') {
        return;
      }
      const emp = employeeMap.get(log.employeeId);
      const existing = map.get(log.employeeId) ?? {
        employeeId: log.employeeId,
        employeeCode: log.employeeCode || emp?.employeeCode || `EMP-${log.employeeId}`,
        fullName: emp?.fullName || `Employee #${log.employeeId}`,
        departmentName:
          emp?.departmentName || (emp ? deptNameMap.get(emp.departmentId) : undefined) || '—',
        absentDays: 0,
        unpaidLeaveDays: 0,
        halfDays: 0,
        totalUnpaidScore: 0,
      };
      if (log.status === 'ABSENT') existing.absentDays += 1;
      if (log.status === 'UNPAID_LEAVE') existing.unpaidLeaveDays += 1;
      if (log.status === 'HALF_DAY') existing.halfDays += 1;
      existing.totalUnpaidScore =
        existing.absentDays + existing.unpaidLeaveDays + existing.halfDays * 0.5;
      map.set(log.employeeId, existing);
    });
    return Array.from(map.values())
      .sort((a, b) => b.totalUnpaidScore - a.totalUnpaidScore)
      .slice(0, 10);
  }, [attendanceLogs, employeeMap, deptNameMap]);

  // =========================================================================
  // TAB 3 COMPUTATIONS: HR Salary Dashboard
  // =========================================================================
  const sortedRunsAsc = useMemo(
    () =>
      [...payrollRuns].sort(
        (a, b) => a.payYear * 100 + a.payMonth - (b.payYear * 100 + b.payMonth),
      ),
    [payrollRuns],
  );

  const sortedRunsDesc = useMemo(() => [...sortedRunsAsc].reverse(), [sortedRunsAsc]);

  const latestRun = sortedRunsDesc[0] ?? null;
  const latestNetPay = latestRun ? Number(latestRun.totalNetPay) || 0 : 0;
  const avgNetPay =
    latestRun && latestRun.totalEmployees > 0
      ? latestNetPay / latestRun.totalEmployees
      : 0;

  /**
   * Salary Trend: maps chronological `payrollRuns` by `payYear-payMonth`
   * to amber/gold bar + trend line data points.
   */
  const salaryTrendData = useMemo<BarTrendPoint[]>(
    () =>
      sortedRunsAsc.slice(-12).map((run) => ({
        label: formatYearMonth(`${run.payYear}-${String(run.payMonth).padStart(2, '0')}`),
        value: Number(run.totalNetPay) || 0,
      })),
    [sortedRunsAsc],
  );

  /**
   * Headcount & Payroll by Department: groups active employees by department
   * and computes each department's proportional share of the latest monthly net pay.
   */
  const deptPayrollSegments = useMemo<DonutSegment[]>(() => {
    const counts = new Map<string, number>();
    activeEmployees.forEach((emp) => {
      const name = emp.departmentName || deptNameMap.get(emp.departmentId) || 'Unassigned';
      counts.set(name, (counts.get(name) ?? 0) + 1);
    });
    const totalActive = activeEmployees.length;
    return Array.from(counts.entries())
      .sort((a, b) => b[1] - a[1])
      .map(([name, headcount], idx) => {
        const estPayroll = totalActive > 0 ? (headcount / totalActive) * latestNetPay : 0;
        return {
          label: name,
          value: headcount,
          color: DONUT_PALETTE[idx % DONUT_PALETTE.length],
          extra: latestNetPay > 0 ? `• ${formatCurrency(estPayroll)}` : undefined,
        };
      });
  }, [activeEmployees, deptNameMap, latestNetPay]);

  const frequentAbsentColumns: Column<FrequentAbsentRow>[] = [
    { key: 'employeeCode', header: 'Code' },
    { key: 'fullName', header: 'Employee Name' },
    { key: 'departmentName', header: 'Department' },
    { key: 'absentDays', header: 'Absent' },
    { key: 'unpaidLeaveDays', header: 'Unpaid Leave' },
    { key: 'halfDays', header: 'Half Day' },
    {
      key: 'totalUnpaidScore',
      header: 'Total Impact',
      render: (row) => (
        <Badge variant={row.totalUnpaidScore >= 3 ? 'red' : 'amber'}>
          {row.totalUnpaidScore} days
        </Badge>
      ),
    },
  ];

  const payrollRunColumns: Column<PayrollRunResponse>[] = [
    {
      key: 'period',
      header: 'Period',
      render: (row) => (
        <span className="font-semibold text-slate-900">
          {row.payYear}-{String(row.payMonth).padStart(2, '0')}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <Badge variant={statusBadgeVariant(row.status)}>{row.status}</Badge>,
    },
    { key: 'totalEmployees', header: 'Employees' },
    {
      key: 'totalNetPay',
      header: 'Total Net Pay',
      render: (row) => (
        <span className="font-semibold text-slate-900">{formatCurrency(row.totalNetPay)}</span>
      ),
    },
    {
      key: 'avgNet',
      header: 'Avg / Employee',
      render: (row) =>
        row.totalEmployees > 0
          ? formatCurrency(row.totalNetPay / row.totalEmployees)
          : '—',
    },
    { key: 'runBy', header: 'Run By' },
    {
      key: 'runAt',
      header: 'Run Date',
      render: (row) => (row.runAt ? String(row.runAt).slice(0, 10) : '—'),
    },
  ];

  const maxDeptCount = Math.max(...employeesByDept.map((d) => d.count), 1);

  return (
    <div className="space-y-6">
      {/* Top centered WorkPulse Dashboard heading */}
      <div className="relative flex flex-col items-center justify-center pt-1 text-center">
        <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">
          <span className="text-[#f97316]">HR &amp; Payroll Management</span>{' '}
          <span className="text-[#0f172a]">Dashboard</span>
        </h1>
        <p className="mt-1 text-xs text-slate-500">
          Real-time workforce demographics, attendance &amp; absenteeism, and payroll analytics
        </p>

        <button
          type="button"
          onClick={loadDashboardData}
          disabled={loading}
          className="mt-3 inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-600 shadow-sm transition-colors hover:border-[#0b4a8b]/40 hover:text-[#0b4a8b] disabled:opacity-50 sm:absolute sm:right-0 sm:top-1 sm:mt-0"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin text-[#f97316]' : ''}`} />
          <span>{loading ? 'Refreshing...' : 'Refresh'}</span>
        </button>
      </div>

      {/* Non-blocking notice if any role-restricted endpoint returned 403/error */}
      {restrictedEndpoints.length > 0 && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-2.5 text-xs text-amber-800">
          Some metrics are limited for your role ({restrictedEndpoints.join(', ')} unavailable).
        </div>
      )}

      {/* 3 Orange-Underlined Dashboard Tabs */}
      <div className="flex flex-wrap justify-center gap-2 border-b border-slate-200 bg-white/60 px-2 pt-1 rounded-t-xl">
        {DASHBOARD_TABS.map((tab) => {
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`border-b-2 px-4 py-3 text-sm transition-colors ${
                isActive
                  ? 'border-[#f97316] font-semibold text-[#f97316]'
                  : 'border-transparent font-medium text-slate-500 hover:border-slate-300 hover:text-slate-800'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* =================================================================== */}
      {/* TAB 1: HR Employee Demographic Dashboard                            */}
      {/* =================================================================== */}
      {activeTab === 'demographic' && (
        <div className="space-y-6">
          {/* 5 KPI Cards */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
            <KpiCard
              label="Total Employees"
              value={totalEmployees}
              hint={`${departments.length} departments`}
              icon={<Users className="h-6 w-6 text-[#0b4a8b]" />}
              badgeBgClass="bg-blue-50"
            />
            <KpiCard
              label="Active Staff"
              value={activeEmployees.length}
              hint={
                totalEmployees > 0
                  ? `${Math.round((activeEmployees.length / totalEmployees) * 100)}% of workforce`
                  : 'No records yet'
              }
              icon={<UserCheck className="h-6 w-6 text-emerald-600" />}
              badgeBgClass="bg-emerald-50"
            />
            <KpiCard
              label="Relieved / Offboarding"
              value={relieveRequests.length}
              hint={`${offboardingInProgressCount} in progress · ${inactiveEmployees.length} inactive`}
              icon={<UserX className="h-6 w-6 text-[#f97316]" />}
              badgeBgClass="bg-orange-50"
            />
            <KpiCard
              label="Open Recruitment"
              value={openRecruitmentReqs.length}
              hint={`${openHeadcount} open headcount`}
              icon={<Briefcase className="h-6 w-6 text-indigo-600" />}
              badgeBgClass="bg-indigo-50"
            />
            <KpiCard
              label="Departments"
              value={departments.length}
              hint={`${departments.filter((d) => d.active !== false).length} active`}
              icon={<Building2 className="h-6 w-6 text-teal-600" />}
              badgeBgClass="bg-teal-50"
            />
          </div>

          {/* Charts Grid */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            {/* Employee Trend (SVG vertical bar + trend line) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-7">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-base font-semibold text-slate-900">Employee Trend</h2>
                  <p className="text-xs text-slate-500">Monthly employee joining headcount &amp; trend</p>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-blue-50 px-2.5 py-1 text-xs font-medium text-[#0b4a8b]">
                  <TrendingUp className="h-3.5 w-3.5" />
                  By Joining Month
                </span>
              </div>
              <SvgBarTrendChart
                data={employeeTrendData}
                barColor="#0b4a8b"
                lineColor="#f97316"
                emptyText="No employee joining dates available"
              />
            </div>

            {/* Workforce Status Breakdown (SVG donut) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-5">
              <div className="mb-4">
                <h2 className="text-base font-semibold text-slate-900">Workforce Status Breakdown</h2>
                <p className="text-xs text-slate-500">Active staff vs offboarding &amp; relieved</p>
              </div>
              <SvgDonutChart
                segments={workforceStatusSegments}
                centerLabel="Total"
                centerValue={totalEmployees}
                emptyText="No employee records found"
              />
            </div>

            {/* No. of Employees by Department (horizontal teal bar chart) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-12">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-base font-semibold text-slate-900">
                    No. of Employees by Department
                  </h2>
                  <p className="text-xs text-slate-500">
                    Headcount distribution across organizational departments
                  </p>
                </div>
                <span className="text-xs font-medium text-teal-700">
                  {employeesByDept.length} departments
                </span>
              </div>

              {employeesByDept.length === 0 ? (
                <div className="py-10 text-center text-sm text-slate-400">
                  No department headcount data available
                </div>
              ) : (
                <div className="space-y-3">
                  {employeesByDept.map((dept) => {
                    const pctWidth = Math.max(4, Math.round((dept.count / maxDeptCount) * 100));
                    return (
                      <div key={dept.name} className="grid grid-cols-12 items-center gap-3">
                        <div className="col-span-4 truncate text-xs font-medium text-slate-700 sm:col-span-3">
                          {dept.name}
                        </div>
                        <div className="col-span-7 sm:col-span-8">
                          <div className="h-5 w-full overflow-hidden rounded-full bg-slate-100">
                            <div
                              className="h-full rounded-full bg-teal-600 transition-all duration-300"
                              style={{ width: `${dept.count === 0 ? 0 : pctWidth}%` }}
                            />
                          </div>
                        </div>
                        <div className="col-span-1 text-right text-xs font-bold text-slate-900">
                          {dept.count}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* =================================================================== */}
      {/* TAB 2: Absenteeism Dashboard                                        */}
      {/* =================================================================== */}
      {activeTab === 'absenteeism' && (
        <div className="space-y-6">
          {/* 3 KPI Cards */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <KpiCard
              label="Attendance Rate %"
              value={`${attendanceStats.ratePct}%`}
              hint={`Across ${attendanceStats.total} logged attendance records`}
              icon={<CheckCircle2 className="h-6 w-6 text-emerald-600" />}
              badgeBgClass="bg-emerald-50"
            />
            <KpiCard
              label="Unpaid / Absent Days"
              value={attendanceStats.unpaidAbsentDays}
              hint={`${attendanceStats.counts.ABSENT} absent · ${attendanceStats.counts.UNPAID_LEAVE} unpaid leave`}
              icon={<CalendarOff className="h-6 w-6 text-rose-600" />}
              badgeBgClass="bg-rose-50"
            />
            <KpiCard
              label="Pending Leave Requests"
              value={pendingLeaveCount}
              hint={`${leaveRequests.length} total leave requests`}
              icon={<Clock className="h-6 w-6 text-[#f97316]" />}
              badgeBgClass="bg-orange-50"
            />
          </div>

          {/* Charts */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            {/* Attendance Status Breakdown (SVG bar chart) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-7">
              <div className="mb-4">
                <h2 className="text-base font-semibold text-slate-900">
                  Attendance Status Breakdown
                </h2>
                <p className="text-xs text-slate-500">
                  Distribution across Present, Absent, Half Day, Paid Leave, and Unpaid Leave
                </p>
              </div>
              {attendanceStats.total === 0 ? (
                <div className="flex h-60 items-center justify-center text-sm text-slate-400">
                  No attendance logs recorded
                </div>
              ) : (
                (() => {
                  const statusBars = [
                    { label: 'Present', count: attendanceStats.counts.PRESENT, color: '#10b981' },
                    { label: 'Absent', count: attendanceStats.counts.ABSENT, color: '#ef4444' },
                    { label: 'Half Day', count: attendanceStats.counts.HALF_DAY, color: '#f59e0b' },
                    { label: 'Paid Leave', count: attendanceStats.counts.PAID_LEAVE, color: '#0b4a8b' },
                    { label: 'Unpaid Leave', count: attendanceStats.counts.UNPAID_LEAVE, color: '#f97316' },
                  ];
                  const maxCount = Math.max(...statusBars.map((b) => b.count), 1);
                  const w = 520;
                  const h = 225;
                  const padL = 40;
                  const padR = 16;
                  const padT = 22;
                  const padB = 34;
                  const cW = w - padL - padR;
                  const cH = h - padT - padB;
                  const slot = cW / statusBars.length;
                  const barW = 44;

                  return (
                    <div className="w-full overflow-x-auto">
                      <svg viewBox={`0 0 ${w} ${h}`} className="h-60 w-full min-w-[400px]">
                        {[0, 0.25, 0.5, 0.75, 1].map((t) => {
                          const y = padT + cH - t * cH;
                          return (
                            <g key={t}>
                              <line x1={padL} y1={y} x2={w - padR} y2={y} stroke="#e2e8f0" strokeDasharray="3 3" />
                              <text x={padL - 8} y={y + 4} textAnchor="end" className="fill-slate-400 text-[10px]">
                                {Math.round(maxCount * t)}
                              </text>
                            </g>
                          );
                        })}
                        {statusBars.map((b, idx) => {
                          const cx = padL + idx * slot + slot / 2;
                          const bH = (b.count / maxCount) * cH;
                          const y = padT + cH - bH;
                          return (
                            <g key={b.label}>
                              <rect
                                x={cx - barW / 2}
                                y={y}
                                width={barW}
                                height={Math.max(bH, 2)}
                                rx="5"
                                fill={b.color}
                              />
                              <text
                                x={cx}
                                y={Math.max(12, y - 6)}
                                textAnchor="middle"
                                className="fill-slate-700 text-[11px] font-semibold"
                              >
                                {b.count}
                              </text>
                              <text
                                x={cx}
                                y={h - 10}
                                textAnchor="middle"
                                className="fill-slate-500 text-[10px] font-medium"
                              >
                                {b.label}
                              </text>
                            </g>
                          );
                        })}
                      </svg>
                    </div>
                  );
                })()
              )}
            </div>

            {/* Leave by Types (SVG donut) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-5">
              <div className="mb-4">
                <h2 className="text-base font-semibold text-slate-900">Leave by Types</h2>
                <p className="text-xs text-slate-500">Requested leave days grouped by leave type</p>
              </div>
              <SvgDonutChart
                segments={leaveByTypeSegments}
                centerLabel="Total Days"
                centerValue={leaveByTypeSegments.reduce((s, x) => s + x.value, 0)}
                emptyText="No leave requests found"
              />
            </div>

            {/* Frequently Absent / Unpaid Employees Table */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-12">
              <div className="mb-4">
                <h2 className="text-base font-semibold text-slate-900">
                  Frequently Absent / Unpaid Employees
                </h2>
                <p className="text-xs text-slate-500">
                  Employees ranked by Absent + Unpaid Leave + Half Day impact
                </p>
              </div>
              <DataTable
                columns={frequentAbsentColumns}
                data={frequentAbsentRows}
                keyExtractor={(row) => row.employeeId}
                emptyMessage="No absent or unpaid leave records found."
              />
            </div>
          </div>
        </div>
      )}

      {/* =================================================================== */}
      {/* TAB 3: HR Salary Dashboard                                          */}
      {/* =================================================================== */}
      {activeTab === 'salary' && (
        <div className="space-y-6">
          {/* 3 KPI Cards */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <KpiCard
              label="Latest Monthly Net Pay"
              value={formatCurrency(latestNetPay)}
              hint={
                latestRun
                  ? `Period ${latestRun.payYear}-${String(latestRun.payMonth).padStart(2, '0')} (${latestRun.status})`
                  : 'No payroll runs yet'
              }
              icon={<DollarSign className="h-6 w-6 text-amber-600" />}
              badgeBgClass="bg-amber-50"
            />
            <KpiCard
              label="Avg Net Pay / Employee"
              value={formatCurrency(avgNetPay)}
              hint={
                latestRun
                  ? `Across ${latestRun.totalEmployees} employees in latest run`
                  : 'Calculated from latest run'
              }
              icon={<Users className="h-6 w-6 text-[#0b4a8b]" />}
              badgeBgClass="bg-blue-50"
            />
            <KpiCard
              label="Total Payroll Runs"
              value={payrollRuns.length}
              hint={`${payrollRuns.filter((r) => r.status === 'COMPLETED' || r.status === 'LOCKED' || r.status === 'PAID').length} finalized runs`}
              icon={<Layers className="h-6 w-6 text-[#f97316]" />}
              badgeBgClass="bg-orange-50"
            />
          </div>

          {/* Charts */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            {/* Salary Trend (SVG amber/gold bar + trend line) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-7">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-base font-semibold text-slate-900">Salary Trend</h2>
                  <p className="text-xs text-slate-500">
                    Monthly total net payroll disbursement across payroll runs
                  </p>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2.5 py-1 text-xs font-medium text-amber-700">
                  <TrendingUp className="h-3.5 w-3.5" />
                  By Pay Period
                </span>
              </div>
              <SvgBarTrendChart
                data={salaryTrendData}
                barColor="#f59e0b"
                lineColor="#0b4a8b"
                formatValue={formatCurrency}
                emptyText="No payroll runs available"
              />
            </div>

            {/* Headcount & Payroll by Department (SVG donut) */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-5">
              <div className="mb-4">
                <h2 className="text-base font-semibold text-slate-900">
                  Headcount &amp; Payroll by Department
                </h2>
                <p className="text-xs text-slate-500">
                  Active headcount share &amp; proportional net pay allocation
                </p>
              </div>
              <SvgDonutChart
                segments={deptPayrollSegments}
                centerLabel="Active"
                centerValue={activeEmployees.length}
                emptyText="No active department headcount"
              />
            </div>

            {/* Recent Payroll Runs Table */}
            <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-sm lg:col-span-12">
              <div className="mb-4">
                <h2 className="text-base font-semibold text-slate-900">Recent Payroll Runs</h2>
                <p className="text-xs text-slate-500">
                  Historical monthly payroll runs ordered most recent first
                </p>
              </div>
              <DataTable
                columns={payrollRunColumns}
                data={sortedRunsDesc}
                keyExtractor={(row) => row.id}
                emptyMessage="No payroll runs found."
              />
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default HrDashboardPage;
