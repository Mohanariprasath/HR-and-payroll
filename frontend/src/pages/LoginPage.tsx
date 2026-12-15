import React, { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import {
  Building2,
  KeyRound,
  Sparkles,
  Users,
  Wallet,
  CalendarClock,
  UserPlus,
  UserMinus,
  ShieldCheck,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { AlertBanner, Button, Input } from '../components/UiPrimitives';

const ROLE_PRESETS = [
  { label: 'Admin', email: 'admin@workpulse.local', pass: 'Admin@123' },
  { label: 'HR Admin', email: 'hr.admin@workpulse.local', pass: 'HrAdmin@123' },
  { label: 'Payroll', email: 'payroll@workpulse.local', pass: 'Payroll@123' },
  { label: 'Manager', email: 'manager@workpulse.local', pass: 'Manager@123' },
  { label: 'Employee', email: 'employee@workpulse.local', pass: 'Employee@123' },
];

/**
 * Single sign-in page for all WorkPulse HR & Payroll departments and roles.
 */
export const LoginPage: React.FC = () => {
  const { isAuthenticated, login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  const fillPreset = (presetEmail: string, presetPass: string) => {
    setEmail(presetEmail);
    setPassword(presetPass);
    setError(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await login(email.trim(), password);
      navigate('/', { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign in. Please check your credentials.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden bg-gradient-to-br from-[#06264a] via-[#0b4a8b] to-[#0f3d6e] px-4 py-10">
      {/* Subtle decorative glow orbs */}
      <div className="pointer-events-none absolute -left-24 -top-24 h-96 w-96 rounded-full bg-[#f97316]/20 blur-3xl" />
      <div className="pointer-events-none absolute -bottom-24 -right-24 h-96 w-96 rounded-full bg-sky-400/20 blur-3xl" />

      <div className="relative z-10 grid w-full max-w-5xl overflow-hidden rounded-3xl border border-white/15 bg-white/10 shadow-2xl backdrop-blur-xl lg:grid-cols-5">
        {/* Left Hero Panel */}
        <div className="hidden flex-col justify-between bg-gradient-to-br from-[#08325f]/90 to-[#0b4a8b]/80 p-10 text-white lg:col-span-2 lg:flex">
          <div>
            <div className="inline-flex items-center gap-2.5 rounded-2xl border border-white/15 bg-white/10 px-3.5 py-2">
              <Building2 className="h-5 w-5 text-[#f97316]" />
              <span className="text-sm font-bold tracking-wider">WORKPULSE</span>
            </div>
            <h2 className="mt-6 text-3xl font-extrabold leading-tight tracking-tight">
              Modern HR &amp; <span className="text-[#fb923c]">Payroll</span> Suite
            </h2>
            <p className="mt-3 text-sm leading-relaxed text-blue-100/85">
              One unified portal connecting Recruitment, Time Office, Leave, Payroll &amp; PDF Payslips, and Offboarding.
            </p>
          </div>

          <div className="my-8 space-y-3.5 text-sm">
            {[
              { icon: UserPlus, text: 'Recruitment → Auto-Hire Pipeline' },
              { icon: Users, text: 'Departments, Staff & Documents' },
              { icon: CalendarClock, text: 'Attendance & Leave Balances' },
              { icon: Wallet, text: 'Period-Locked Payroll & PDF Payslips' },
              { icon: UserMinus, text: 'Department NOCs & F&F Relieve' },
            ].map(({ icon: Icon, text }) => (
              <div key={text} className="flex items-center gap-3 text-blue-50">
                <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-white/10 text-[#fb923c]">
                  <Icon className="h-4 w-4" />
                </div>
                <span>{text}</span>
              </div>
            ))}
          </div>

          <div className="flex items-center gap-2 text-xs text-blue-200/80">
            <ShieldCheck className="h-4 w-4 text-emerald-400" />
            <span>Role-Based Access Control • MySQL 8 Verified</span>
          </div>
        </div>

        {/* Right Sign-In Card */}
        <div className="bg-white p-8 sm:p-10 lg:col-span-3">
          <div className="mb-6">
            <div className="mb-2 flex items-center gap-2 lg:hidden">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0b4a8b] text-white">
                <Building2 className="h-5 w-5" />
              </div>
              <span className="text-base font-bold text-[#0b4a8b]">WORKPULSE</span>
            </div>
            <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">
              Sign in to <span className="text-[#f97316]">WorkPulse</span>
            </h1>
            <p className="mt-1 text-sm text-slate-500">Single sign-in portal for all departments and roles</p>
          </div>

          <AlertBanner type="error" message={error} onClose={() => setError(null)} />

          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Email Address"
              type="email"
              placeholder="admin@workpulse.local"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              autoComplete="email"
            />
            <Input
              label="Password"
              type="password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
            />

            <Button
              type="submit"
              loading={loading}
              className="mt-2 w-full !bg-[#f97316] !bg-none hover:!bg-[#ea580c] focus:!ring-[#f97316]/40"
            >
              <KeyRound className="h-4 w-4" />
              <span>Sign In</span>
            </Button>
          </form>

          {/* 1-click role presets for fast testing across departments */}
          <div className="mt-6 border-t border-slate-100 pt-5">
            <div className="mb-2.5 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-slate-400">
              <Sparkles className="h-3.5 w-3.5 text-[#f97316]" />
              <span>Quick-Fill Department Logins</span>
            </div>
            <div className="flex flex-wrap gap-2">
              {ROLE_PRESETS.map((preset) => (
                <button
                  key={preset.label}
                  type="button"
                  onClick={() => fillPreset(preset.email, preset.pass)}
                  className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-slate-700 transition-all hover:border-[#0b4a8b]/40 hover:bg-blue-50 hover:text-[#0b4a8b]"
                >
                  {preset.label}
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default LoginPage;
