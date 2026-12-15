import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './auth/AuthContext';
import { Layout } from './components/Layout';
import LoginPage from './pages/LoginPage';
import HrDashboardPage from './pages/HrDashboardPage';
import HrPayrollPage from './pages/HrPayrollPage';
import LeavePage from './pages/LeavePage';
import RecruitmentPage from './pages/RecruitmentPage';
import AdminDocsPage from './pages/AdminDocsPage';
import RelievePage from './pages/RelievePage';

/**
 * Route guard that ensures only authenticated users can access wrapped routes.
 * Unauthenticated visitors are redirected to `/login`.
 */
const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated } = useAuth();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
};

/**
 * Role-based landing page redirector.
 * Sends each signed-in user to the most relevant starting module for their role:
 * - ADMIN / HR_ADMIN / PAYROLL_OFFICER / MANAGER -> `/hr/dashboard`
 * - EMPLOYEE        -> `/hr/attendance`
 * - FINANCE_OFFICER -> `/hr/relieve`
 */
const RoleHomeRedirect: React.FC = () => {
  const { user } = useAuth();
  const role = (user?.role ?? '').toUpperCase();
  if (role === 'EMPLOYEE') {
    return <Navigate to="/hr/attendance" replace />;
  }
  if (role === 'FINANCE_OFFICER') {
    return <Navigate to="/hr/relieve" replace />;
  }
  return <Navigate to="/hr/dashboard" replace />;
};

/**
 * Root application component configuring authentication context and client-side routing.
 * Public `/login` sits outside `ProtectedRoute`; all `/hr/*` feature routes render inside `Layout`.
 */
export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <Layout />
              </ProtectedRoute>
            }
          >
            {/* Default & fallback routes resolve to each role's starting page */}
            <Route index element={<RoleHomeRedirect />} />
            <Route path="hr" element={<RoleHomeRedirect />} />
            {/* HR & Payroll module routes; HrPayrollPage switches views via its `section` prop */}
            <Route path="hr/dashboard" element={<HrDashboardPage />} />
            <Route path="hr/recruitment" element={<RecruitmentPage />} />
            <Route path="hr/departments" element={<HrPayrollPage section="org" />} />
            <Route path="hr/salary" element={<HrPayrollPage section="salary" />} />
            <Route path="hr/attendance" element={<HrPayrollPage section="attendance" />} />
            <Route path="hr/leave" element={<LeavePage />} />
            <Route path="hr/admin-docs" element={<AdminDocsPage />} />
            <Route path="hr/payroll" element={<HrPayrollPage section="payroll" />} />
            <Route path="hr/relieve" element={<RelievePage />} />
          </Route>
          {/* Catch-all redirects unknown paths to the user's role home */}
          <Route path="*" element={<RoleHomeRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
