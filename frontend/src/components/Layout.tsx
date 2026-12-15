import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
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
import { Badge, Button } from './UiPrimitives';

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
    <div className="flex h-full flex-col bg-slate-900 text-slate-200">
      <div className="flex h-16 items-center justify-between border-b border-slate-800 px-5">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-white shadow-sm">
            <Building2 className="h-4 w-4" />
          </div>
          <div>
            <div className="text-sm font-bold tracking-wide text-white">TACTIVE ERP</div>
            <div className="text-[10px] font-medium uppercase tracking-wider text-slate-400">
              Enterprise Suite
            </div>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setSidebarOpen(false)}
          className="rounded-lg p-1 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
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
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <Icon className="h-4 w-4 shrink-0" />
              <span className="truncate">{label}</span>
            </NavLink>
          ),
        )}
      </nav>

      <div className="border-t border-slate-800 p-4 text-xs text-slate-400">
        <div className="truncate font-medium text-slate-200">{user?.email}</div>
        <div className="mt-0.5">Connected to Tactive API</div>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-slate-50">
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
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-slate-200 bg-white/95 px-4 backdrop-blur sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
              aria-label="Open menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="hidden text-sm font-medium text-slate-500 sm:inline">
              Unified Operations, Finance & Campus Management
            </span>
          </div>

          <div className="flex items-center gap-3">
            <div className="flex items-center gap-2 text-right">
              <span className="text-sm font-medium text-slate-800">{user?.fullName || 'User'}</span>
              {user?.role && <Badge variant="indigo">{user.role}</Badge>}
            </div>
            <Button variant="secondary" size="sm" onClick={handleLogout}>
              <LogOut className="h-3.5 w-3.5" />
              <span>Logout</span>
            </Button>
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
