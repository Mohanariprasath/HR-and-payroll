import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  UserPlus,
  Users,
  DollarSign,
  CalendarClock,
  CalendarCheck,
  FileText,
  Wallet,
  UserX,
  LogOut,
  Menu,
  X,
  Building2,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';

/** Metadata for a sidebar navigation link, including allowed user roles. */
interface NavItem {
  to: string;
  label: string;
  icon: React.FC<{ className?: string }>;
  roles: string[];
}

/**
 * Master list of HR & Payroll sidebar routes.
 * Each entry specifies which roles can see the link in the navigation drawer.
 */
const NAV_ITEMS: NavItem[] = [
  {
    to: '/hr/dashboard',
    label: 'HR Dashboard',
    icon: BarChart3,
    roles: ['ADMIN', 'HR_ADMIN', 'PAYROLL_OFFICER', 'MANAGER'],
  },
  {
    to: '/hr/recruitment',
    label: 'Recruitment',
    icon: UserPlus,
    roles: ['ADMIN', 'HR_ADMIN', 'MANAGER'],
  },
  {
    to: '/hr/departments',
    label: 'Departments & Staff',
    icon: Users,
    roles: ['ADMIN', 'HR_ADMIN', 'MANAGER'],
  },
  {
    to: '/hr/salary',
    label: 'Salary Structures',
    icon: DollarSign,
    roles: ['ADMIN', 'HR_ADMIN'],
  },
  {
    to: '/hr/attendance',
    label: 'Attendance Logs',
    icon: CalendarClock,
    roles: ['ADMIN', 'HR_ADMIN', 'PAYROLL_OFFICER', 'MANAGER', 'EMPLOYEE'],
  },
  {
    to: '/hr/leave',
    label: 'Leave & Holidays',
    icon: CalendarCheck,
    roles: ['ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'],
  },
  {
    to: '/hr/admin-docs',
    label: 'Admin & Docs',
    icon: FileText,
    roles: ['ADMIN', 'HR_ADMIN', 'MANAGER', 'EMPLOYEE'],
  },
  {
    to: '/hr/payroll',
    label: 'Payroll & Payslips',
    icon: Wallet,
    roles: ['ADMIN', 'HR_ADMIN', 'PAYROLL_OFFICER', 'EMPLOYEE'],
  },
  {
    to: '/hr/relieve',
    label: 'Relieve & F&F',
    icon: UserX,
    roles: ['ADMIN', 'HR_ADMIN', 'MANAGER', 'FINANCE_OFFICER', 'EMPLOYEE'],
  },
];

/**
 * Main application shell with a responsive sidebar, top header bar, and `<Outlet />` for page content.
 * Filters `NAV_ITEMS` against the logged-in user's role so each user only sees permitted modules.
 */
export const Layout: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  // Controls visibility of the mobile slide-over sidebar drawer
  const [sidebarOpen, setSidebarOpen] = useState(false);

  /** Clears auth state and returns the user to the login screen. */
  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  // Shared sidebar markup used by both the mobile drawer and fixed desktop sidebar
  const sidebarContent = (
    <div className="flex h-full flex-col bg-[#0b4a8b] text-blue-100">
      <div className="flex h-16 items-center justify-between border-b border-white/15 px-5">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#f97316] text-white shadow-sm">
            <Building2 className="h-4 w-4" />
          </div>
          <div>
            <div className="text-sm font-bold tracking-wide text-white">WORKPULSE</div>
            <div className="text-[10px] font-medium uppercase tracking-wider text-blue-200">
              HR &amp; Payroll
            </div>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setSidebarOpen(false)}
          className="rounded-lg p-1 text-blue-200 hover:bg-white/10 hover:text-white lg:hidden"
          aria-label="Close sidebar"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
        {/* Filter sidebar links to only those matching the current user's role */}
        {NAV_ITEMS.filter((item) => item.roles.includes((user?.role ?? '').toUpperCase())).map(
          ({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-[#f97316] text-white shadow-sm'
                    : 'text-blue-100 hover:bg-white/10 hover:text-white'
                }`
              }
            >
              <Icon className="h-4 w-4 shrink-0" />
              <span className="truncate">{label}</span>
            </NavLink>
          ),
        )}
      </nav>

      <div className="border-t border-white/15 p-4 text-xs text-blue-200">
        <div className="truncate font-medium text-white">{user?.email}</div>
        <div className="mt-0.5 text-blue-200/80">Connected to WorkPulse API</div>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-[#f4f6f9]">
      {/* Mobile sidebar backdrop */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-900/50 backdrop-blur-sm lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Mobile drawer */}
      <aside
        className={`fixed inset-y-0 left-0 z-50 w-64 transform transition-transform duration-200 lg:hidden ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        {sidebarContent}
      </aside>

      {/* Fixed desktop sidebar */}
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-64 lg:block">{sidebarContent}</aside>

      {/* Main area */}
      <div className="flex min-h-screen flex-col lg:pl-64">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-white/15 bg-[#0b4a8b] px-4 text-white shadow-sm sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg p-2 text-blue-100 hover:bg-white/10 hover:text-white lg:hidden"
              aria-label="Open menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="flex items-center gap-2 lg:hidden">
              <span className="text-sm font-bold tracking-wider text-white">WORKPULSE</span>
            </div>
            <span className="hidden text-sm font-medium text-blue-100 sm:inline">
              WORKPULSE · Unified HR &amp; Payroll Management
            </span>
          </div>

          <div className="flex items-center gap-3">
            <div className="flex items-center gap-2 text-right">
              <span className="text-sm font-medium text-white">{user?.fullName || 'User'}</span>
              {user?.role && (
                <span className="inline-flex items-center rounded-full bg-[#f97316] px-2.5 py-0.5 text-xs font-semibold text-white shadow-sm">
                  {user.role}
                </span>
              )}
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="inline-flex items-center gap-1.5 rounded-lg border border-white/25 bg-white/10 px-3 py-1.5 text-xs font-medium text-white transition-colors hover:bg-white/20"
            >
              <LogOut className="h-3.5 w-3.5" />
              <span>Logout</span>
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8">
          <div className="mx-auto max-w-7xl">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
};
