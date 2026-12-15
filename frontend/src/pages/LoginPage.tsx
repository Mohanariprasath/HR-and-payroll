import React, { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { Building2, KeyRound, Sparkles } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { AlertBanner, Button, Input } from '../components/UiPrimitives';

/**
 * Sign-in page for the WorkPulse HR & Payroll portal.
 * Redirects already-authenticated users straight to `/` (which resolves via `RoleHomeRedirect`).
 */
export const LoginPage: React.FC = () => {
  const { isAuthenticated, login } = useAuth();
  const navigate = useNavigate();

  // Form field and submission feedback state
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  // Skip login screen if the user already has an active session
  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  /** Pre-fills the demo admin credentials for quick testing. */
  const fillAdminDemo = () => {
    setEmail('admin@workpulse.local');
    setPassword('Admin@123');
    setError(null);
  };

  /** Submits credentials to `AuthContext.login` and navigates to `/` on success. */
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
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-[#062a52] via-[#0b4a8b] to-[#0f3d73] px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-white/15 border-t-4 border-t-[#f97316] bg-white p-8 shadow-2xl">
        <div className="mb-6 flex flex-col items-center text-center">
          <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-[#0b4a8b] text-white shadow-md ring-2 ring-[#f97316]/40">
            <Building2 className="h-6 w-6" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            <span className="text-[#0b4a8b]">WorkPulse</span>{' '}
            <span className="text-[#f97316]">HR &amp; Payroll</span>
          </h1>
          <p className="mt-1 text-sm text-slate-500">Single sign-in portal for all departments</p>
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

          <div className="flex flex-col gap-2.5 pt-2">
            <Button
              type="submit"
              loading={loading}
              className="w-full !bg-[#f97316] hover:!bg-[#ea580c] focus:!ring-[#f97316]"
            >
              <KeyRound className="h-4 w-4" />
              <span>Sign In</span>
            </Button>

            <Button type="button" variant="secondary" onClick={fillAdminDemo} className="w-full">
              <Sparkles className="h-4 w-4 text-[#f97316]" />
              <span>Fill Admin Demo</span>
            </Button>
          </div>
        </form>

        <div className="mt-6 rounded-lg bg-slate-50 px-4 py-3 text-center text-xs text-slate-500">
          Demo Admin: <span className="font-mono text-slate-700">admin@workpulse.local</span> /{' '}
          <span className="font-mono text-slate-700">Admin@123</span>
        </div>
      </div>
    </div>
  );
};

export default LoginPage;
