import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './auth/AuthContext';
import { Layout } from './components/Layout';
import LoginPage from './pages/LoginPage';
import HrPayrollPage from './pages/HrPayrollPage';
import LeavePage from './pages/LeavePage';
import RecruitmentPage from './pages/RecruitmentPage';
import AdminDocsPage from './pages/AdminDocsPage';
import RelievePage from './pages/RelievePage';

const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated } = useAuth();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
};

const RoleHomeRedirect: React.FC = () => {
  const { user } = useAuth();
  const role = (user?.role ?? '').toUpperCase();
  if (role === 'PAYROLL_OFFICER') {
    return <Navigate to="/hr/payroll" replace />;
  }
  if (role === 'EMPLOYEE') {
    return <Navigate to="/hr/attendance" replace />;
  }
  if (role === 'FINANCE_OFFICER') {
    return <Navigate to="/hr/relieve" replace />;
  }
  return <Navigate to="/hr/departments" replace />;
};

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
            <Route index element={<RoleHomeRedirect />} />
            <Route path="hr" element={<RoleHomeRedirect />} />
            <Route path="hr/recruitment" element={<RecruitmentPage />} />
            <Route path="hr/departments" element={<HrPayrollPage section="org" />} />
            <Route path="hr/salary" element={<HrPayrollPage section="salary" />} />
            <Route path="hr/attendance" element={<HrPayrollPage section="attendance" />} />
            <Route path="hr/leave" element={<LeavePage />} />
            <Route path="hr/admin-docs" element={<AdminDocsPage />} />
            <Route path="hr/payroll" element={<HrPayrollPage section="payroll" />} />
            <Route path="hr/relieve" element={<RelievePage />} />
          </Route>
          <Route path="*" element={<RoleHomeRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
