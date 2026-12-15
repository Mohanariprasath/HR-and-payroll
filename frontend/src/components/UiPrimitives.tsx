import React from 'react';
import { AlertCircle, CheckCircle2, Info, AlertTriangle, X, Loader2 } from 'lucide-react';

/**
 * Shared shadcn-inspired WorkPulse UI design system used across all HR & Payroll pages.
 */

export const PageHeader: React.FC<{
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
}> = ({ title, subtitle, actions }) => (
  <div className="mb-6 flex flex-col gap-3 border-b border-slate-200/80 pb-4 sm:flex-row sm:items-center sm:justify-between">
    <div>
      <div className="flex items-center gap-2.5">
        <span className="h-6 w-1.5 rounded-full bg-gradient-to-b from-[#f97316] to-[#0b4a8b]" />
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">{title}</h1>
      </div>
      {subtitle && <p className="mt-1 pl-4 text-sm text-slate-500">{subtitle}</p>}
    </div>
    {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
  </div>
);

export const Card: React.FC<{
  title?: string;
  subtitle?: string;
  actions?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
}> = ({ title, subtitle, actions, children, className = '' }) => (
  <div
    className={`animate-fade-up rounded-2xl border border-slate-200/80 bg-white shadow-[0_4px_20px_-4px_rgba(15,23,42,0.06)] transition-shadow hover:shadow-[0_8px_28px_-6px_rgba(15,23,42,0.09)] ${className}`}
  >
    {(title || subtitle || actions) && (
      <div className="flex flex-col gap-2 rounded-t-2xl border-b border-slate-100 bg-slate-50/50 px-6 py-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          {title && <h2 className="text-base font-semibold tracking-tight text-slate-900">{title}</h2>}
          {subtitle && <p className="mt-0.5 text-xs text-slate-500">{subtitle}</p>}
        </div>
        {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
      </div>
    )}
    <div className="p-6">{children}</div>
  </div>
);

export type ButtonVariant = 'primary' | 'secondary' | 'danger' | 'success' | 'ghost';

export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: 'sm' | 'md';
  loading?: boolean;
}

const BUTTON_VARIANTS: Record<ButtonVariant, string> = {
  primary:
    'bg-gradient-to-r from-[#0b4a8b] to-[#135da8] text-white hover:from-[#093d74] hover:to-[#0f4d8c] focus:ring-[#0b4a8b]/40 shadow-sm',
  secondary:
    'border border-slate-200 bg-white text-slate-700 hover:border-slate-300 hover:bg-slate-50 focus:ring-slate-300 shadow-sm',
  danger: 'bg-rose-600 text-white hover:bg-rose-700 focus:ring-rose-500/40 shadow-sm',
  success: 'bg-emerald-600 text-white hover:bg-emerald-700 focus:ring-emerald-500/40 shadow-sm',
  ghost: 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 focus:ring-slate-300',
};

export const Button: React.FC<ButtonProps> = ({
  variant = 'primary',
  size = 'md',
  loading = false,
  disabled,
  className = '',
  children,
  type = 'button',
  ...props
}) => {
  const sizeClass = size === 'sm' ? 'px-3 py-1.5 text-xs' : 'px-4 py-2.5 text-sm';
  return (
    <button
      type={type}
      disabled={disabled || loading}
      className={`inline-flex items-center justify-center gap-1.5 rounded-xl font-medium transition-all active:scale-[0.98] focus:outline-none focus:ring-2 focus:ring-offset-1 disabled:cursor-not-allowed disabled:opacity-50 ${BUTTON_VARIANTS[variant]} ${sizeClass} ${className}`}
      {...props}
    >
      {loading && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
      {children}
    </button>
  );
};

export interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
  helperText?: string;
}

export const Input: React.FC<InputProps> = ({
  label,
  error,
  helperText,
  className = '',
  id,
  ...props
}) => {
  const inputId = id || (label ? label.toLowerCase().replace(/[^a-z0-9]+/g, '-') : undefined);
  return (
    <div className="w-full">
      {label && (
        <label htmlFor={inputId} className="mb-1.5 block text-xs font-semibold tracking-wide text-slate-700">
          {label}
        </label>
      )}
      <input
        id={inputId}
        className={`block w-full rounded-xl border bg-white px-3.5 py-2.5 text-sm text-slate-900 placeholder-slate-400 shadow-sm transition-all focus:outline-none focus:ring-4 ${
          error
            ? 'border-rose-300 focus:border-rose-500 focus:ring-rose-500/15'
            : 'border-slate-200 hover:border-slate-300 focus:border-[#0b4a8b] focus:ring-[#0b4a8b]/15'
        } disabled:bg-slate-100 disabled:text-slate-500 ${className}`}
        {...props}
      />
      {error && <p className="mt-1 text-xs text-rose-600">{error}</p>}
      {!error && helperText && <p className="mt-1 text-xs text-slate-500">{helperText}</p>}
    </div>
  );
};

export interface SelectOption {
  value: string | number;
  label: string;
}

export interface SelectProps extends React.SelectHTMLAttributes<HTMLSelectElement> {
  label?: string;
  error?: string;
  options?: SelectOption[];
}

export const Select: React.FC<SelectProps> = ({
  label,
  error,
  options,
  children,
  className = '',
  id,
  ...props
}) => {
  const selectId = id || (label ? label.toLowerCase().replace(/[^a-z0-9]+/g, '-') : undefined);
  return (
    <div className="w-full">
      {label && (
        <label htmlFor={selectId} className="mb-1.5 block text-xs font-semibold tracking-wide text-slate-700">
          {label}
        </label>
      )}
      <select
        id={selectId}
        className={`block w-full rounded-xl border bg-white px-3.5 py-2.5 text-sm text-slate-900 shadow-sm transition-all focus:outline-none focus:ring-4 ${
          error
            ? 'border-rose-300 focus:border-rose-500 focus:ring-rose-500/15'
            : 'border-slate-200 hover:border-slate-300 focus:border-[#0b4a8b] focus:ring-[#0b4a8b]/15'
        } disabled:bg-slate-100 disabled:text-slate-500 ${className}`}
        {...props}
      >
        {options
          ? options.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))
          : children}
      </select>
      {error && <p className="mt-1 text-xs text-rose-600">{error}</p>}
    </div>
  );
};

export type BadgeVariant = 'slate' | 'indigo' | 'green' | 'amber' | 'red' | 'blue';

const BADGE_STYLES: Record<BadgeVariant, string> = {
  slate: 'bg-slate-100 text-slate-700 ring-slate-200',
  indigo: 'bg-blue-50 text-[#0b4a8b] ring-blue-200',
  green: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  amber: 'bg-orange-50 text-orange-700 ring-orange-200',
  red: 'bg-rose-50 text-rose-700 ring-rose-200',
  blue: 'bg-sky-50 text-sky-700 ring-sky-200',
};

export const Badge: React.FC<{
  variant?: BadgeVariant;
  children: React.ReactNode;
  className?: string;
}> = ({ variant = 'slate', children, className = '' }) => (
  <span
    className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${BADGE_STYLES[variant]} ${className}`}
  >
    {children}
  </span>
);

export function statusBadgeVariant(status?: string | null): BadgeVariant {
  const s = (status || '').toUpperCase();
  if (
    ['ACTIVE', 'APPROVED', 'PAID', 'FULFILLED', 'COMPLETED', 'REIMBURSED', 'AVAILABLE', 'PRESENT', 'PASS', 'JOINED', 'NOC_CLEARED', 'FNF_SETTLED'].includes(s)
  ) {
    return 'green';
  }
  if (
    ['PENDING', 'SUBMITTED', 'PLANNING', 'DRAFT', 'IN_PROGRESS', 'PARTIALLY_PAID', 'MAINTENANCE', 'CHECKED_OUT', 'OPEN', 'INTERVIEWING', 'OFFERED', 'INITIATED', 'NOC_PENDING'].includes(s)
  ) {
    return 'amber';
  }
  if (['REJECTED', 'CANCELLED', 'RETIRED', 'OVERDUE', 'ABSENT', 'FAIL', 'CLOSED', 'EXPIRED', 'RELIEVED'].includes(s)) {
    return 'red';
  }
  if (['CONFIRMED', 'ISSUED', 'RECEIVED', 'ADMIN', 'MANAGER', 'VERIFIED'].includes(s)) {
    return 'indigo';
  }
  return 'slate';
}

export type AlertType = 'error' | 'success' | 'warning' | 'info';

const ALERT_STYLES: Record<AlertType, { wrapper: string; Icon: React.FC<{ className?: string }> }> = {
  error: {
    wrapper: 'border-rose-200 bg-rose-50/90 text-rose-800 shadow-sm',
    Icon: AlertCircle,
  },
  success: {
    wrapper: 'border-emerald-200 bg-emerald-50/90 text-emerald-800 shadow-sm',
    Icon: CheckCircle2,
  },
  warning: {
    wrapper: 'border-amber-200 bg-amber-50/90 text-amber-800 shadow-sm',
    Icon: AlertTriangle,
  },
  info: {
    wrapper: 'border-blue-200 bg-blue-50/90 text-[#0b4a8b] shadow-sm',
    Icon: Info,
  },
};

export const AlertBanner: React.FC<{
  type?: AlertType;
  variant?: AlertType;
  message?: string | null;
  children?: React.ReactNode;
  onClose?: () => void;
  className?: string;
}> = ({ type, variant, message, children, onClose, className = '' }) => {
  const content = message ?? children;
  if (!content) return null;
  const resolvedType: AlertType = type ?? variant ?? 'info';
  const { wrapper, Icon } = ALERT_STYLES[resolvedType];

  return (
    <div className={`mb-4 flex items-start gap-2.5 rounded-xl border px-4 py-3 text-sm ${wrapper} ${className}`}>
      <Icon className="mt-0.5 h-4 w-4 shrink-0" />
      <div className="flex-1 break-words font-medium">{content}</div>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          className="shrink-0 rounded-lg p-0.5 opacity-70 transition-opacity hover:opacity-100"
          aria-label="Dismiss"
        >
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
};

export interface Column<T> {
  key: string;
  header: string;
  render?: (row: T) => React.ReactNode;
  className?: string;
}

export function DataTable<T>({
  columns,
  data,
  emptyMessage = 'No records found.',
  keyExtractor,
  onRowClick,
}: {
  columns: Column<T>[];
  data: T[];
  emptyMessage?: string;
  keyExtractor?: (row: T, index: number) => string | number;
  onRowClick?: (row: T) => void;
}) {
  return (
    <div className="overflow-x-auto rounded-xl border border-slate-200/90 bg-white">
      <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
        <thead className="bg-slate-50/90">
          <tr>
            {columns.map((col) => (
              <th
                key={col.key}
                className={`whitespace-nowrap px-4 py-3.5 text-[11px] font-bold uppercase tracking-wider text-slate-600 ${col.className || ''}`}
              >
                {col.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100 bg-white">
          {data.length === 0 ? (
            <tr>
              <td colSpan={columns.length} className="px-4 py-10 text-center text-sm text-slate-400">
                {emptyMessage}
              </td>
            </tr>
          ) : (
            data.map((row, idx) => {
              const rowKey = keyExtractor
                ? keyExtractor(row, idx)
                : ((row as Record<string, unknown>)?.id as string | number | undefined) ?? idx;
              return (
                <tr
                  key={rowKey}
                  onClick={onRowClick ? () => onRowClick(row) : undefined}
                  className={`transition-colors ${
                    onRowClick ? 'cursor-pointer hover:bg-blue-50/50' : 'hover:bg-slate-50/80'
                  }`}
                >
                  {columns.map((col) => (
                    <td key={col.key} className={`whitespace-nowrap px-4 py-3 text-slate-700 ${col.className || ''}`}>
                      {col.render
                        ? col.render(row)
                        : String((row as Record<string, unknown>)?.[col.key] ?? '—')}
                    </td>
                  ))}
                </tr>
              );
            })
          )}
        </tbody>
      </table>
    </div>
  );
}

export const StatCard: React.FC<{
  label: string;
  value: string | number;
  hint?: string;
  icon?: React.ReactNode;
}> = ({ label, value, hint, icon }) => (
  <div className="relative overflow-hidden rounded-2xl border border-slate-200/80 bg-white p-5 shadow-[0_4px_20px_-4px_rgba(15,23,42,0.06)] transition-all hover:-translate-y-0.5 hover:shadow-md">
    <div className="absolute inset-x-0 top-0 h-1 bg-gradient-to-r from-[#0b4a8b] via-[#1d6ec2] to-[#f97316]" />
    <div className="flex items-center justify-between">
      <span className="text-[11px] font-bold uppercase tracking-wider text-slate-500">{label}</span>
      {icon && <div className="rounded-xl bg-blue-50 p-2 text-[#0b4a8b]">{icon}</div>}
    </div>
    <div className="mt-2.5 text-2xl font-extrabold tracking-tight text-slate-900">{value}</div>
    {hint && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
  </div>
);

export const Tabs: React.FC<{
  tabs: { id: string; label: string }[];
  activeTab: string;
  onChange: (id: string) => void;
}> = ({ tabs, activeTab, onChange }) => (
  <div className="mb-6 inline-flex flex-wrap gap-1 rounded-xl border border-slate-200/80 bg-slate-100/80 p-1">
    {tabs.map((tab) => {
      const active = tab.id === activeTab;
      return (
        <button
          key={tab.id}
          type="button"
          onClick={() => onChange(tab.id)}
          className={`rounded-lg px-4 py-2 text-sm font-medium transition-all ${
            active
              ? 'bg-white text-[#0b4a8b] shadow-sm ring-1 ring-slate-200/70'
              : 'text-slate-600 hover:text-slate-900'
          }`}
        >
          {tab.label}
        </button>
      );
    })}
  </div>
);
