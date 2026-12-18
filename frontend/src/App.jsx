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

function Loading() {
  return (
    <div className="full-center">
      <span className="spinner-border text-primary" role="status" aria-label="Loading" />
    </div>
  );
}

/** Lets the route through only for a signed-in user with the given role. */
function RequireRole({ admin, children }) {
  const { user } = useAuth();
  const location = useLocation();
  if (user === undefined) return <Loading />;
  if (user === null) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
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
        <Route path="reports/user-activity" element={<UserActivityPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      <Route path="/client" element={<RequireRole admin={false}><AppLayout /></RequireRole>}>
        <Route index element={<Navigate to="dashboard" replace />} />
        <Route path="dashboard" element={<DashboardPage />} />
        <Route path="certificates" element={<CertificatesPage />} />
        <Route path="certificates/issue" element={<IssuePage />} />
        <Route path="certificates/verify" element={<VerifyPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      <Route path="*" element={<Home />} />
    </Routes>
  );
}
