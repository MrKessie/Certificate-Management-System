import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { homeFor, useAuth } from './auth';
import AppLayout from './layout/AppLayout';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import { AcademicYearsPage, DepartmentsPage, FacultiesPage, ProgrammesPage, StudentsPage } from './pages/SetupPages';
import UsersPage from './pages/UsersPage';
import CertificatesPage from './pages/CertificatesPage';
import IssuePage from './pages/IssuePage';
import VerifyPage from './pages/VerifyPage';
import UserActivityPage from './pages/UserActivityPage';
import NotFoundPage from './pages/NotFoundPage';
import PublicVerifyPage from './pages/PublicVerifyPage';
import { ChangePasswordPage, ForgotPasswordPage, ResetPasswordPage } from './pages/PasswordPages';
import AccountPage from './pages/AccountPage';
import StudentProfilePage from './pages/StudentProfilePage';
import ReportsPage from './pages/ReportsPage';
import OnlineVerificationsPage from './pages/OnlineVerificationsPage';
import BackupsPage from './pages/BackupsPage';

function Loading() {
  return (
    <div className="full-center">
      <span className="spinner-border text-primary" role="status" aria-label="Loading" />
    </div>
  );
}

/** Lets the route through only for a signed-in user with the given role. */
function RequireRole({ admin, children }) {
  const { user, signedOut } = useAuth();
  const location = useLocation();
  if (user === undefined) return <Loading />;
  // Remember the page only when the session ended by itself, so signing in again returns to it
  if (user === null) return <Navigate to="/login" replace state={signedOut ? null : { from: location.pathname }} />;
  if (user.mustChangePassword) return <Navigate to="/change-password" replace />;
  if (admin !== user.isAdmin) return <Navigate to={homeFor(user)} replace />;
  return children;
}

function Home() {
  const { user } = useAuth();
  if (user === undefined) return <Loading />;
  return <Navigate to={user ? homeFor(user) : '/login'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/verify" element={<PublicVerifyPage />} />
      <Route path="/verify/:code" element={<PublicVerifyPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/reset-password" element={<ResetPasswordPage />} />
      <Route path="/change-password" element={<ChangePasswordPage />} />

      <Route path="/admin" element={<RequireRole admin><AppLayout /></RequireRole>}>
        <Route index element={<Navigate to="dashboard" replace />} />
        <Route path="dashboard" element={<DashboardPage />} />
        <Route path="setup/academic-years" element={<AcademicYearsPage />} />
        <Route path="setup/faculties" element={<FacultiesPage />} />
        <Route path="setup/departments" element={<DepartmentsPage />} />
        <Route path="setup/programmes" element={<ProgrammesPage />} />
        <Route path="setup/students" element={<StudentsPage />} />
        <Route path="setup/users" element={<UsersPage />} />
        <Route path="certificates" element={<CertificatesPage />} />
        <Route path="certificates/issue" element={<IssuePage />} />
        <Route path="certificates/verify" element={<VerifyPage />} />
        <Route path="students/:studentId" element={<StudentProfilePage />} />
        <Route path="reports/statistics" element={<ReportsPage />} />
        <Route path="reports/online-verifications" element={<OnlineVerificationsPage />} />
        <Route path="reports/user-activity" element={<UserActivityPage />} />
        <Route path="system/backups" element={<BackupsPage />} />
        <Route path="account" element={<AccountPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      <Route path="/client" element={<RequireRole admin={false}><AppLayout /></RequireRole>}>
        <Route index element={<Navigate to="dashboard" replace />} />
        <Route path="dashboard" element={<DashboardPage />} />
        <Route path="certificates" element={<CertificatesPage />} />
        <Route path="certificates/issue" element={<IssuePage />} />
        <Route path="certificates/verify" element={<VerifyPage />} />
        <Route path="students/:studentId" element={<StudentProfilePage />} />
        <Route path="account" element={<AccountPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      <Route path="*" element={<Home />} />
    </Routes>
  );
}
