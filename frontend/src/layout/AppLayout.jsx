import { useEffect, useRef, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth';

const logo = `${import.meta.env.BASE_URL}uew-logo.png`;

const adminNav = [
  { section: 'Dashboard', items: [{ to: '/admin/dashboard', icon: 'bi-speedometer2', label: 'Dashboard' }] },
  {
    section: 'Setup',
    items: [
      { to: '/admin/setup/academic-years', icon: 'bi-calendar3', label: 'Academic Years' },
      { to: '/admin/setup/faculties', icon: 'bi-bank', label: 'Faculties' },
      { to: '/admin/setup/departments', icon: 'bi-diagram-3', label: 'Departments' },
      { to: '/admin/setup/programmes', icon: 'bi-journal-bookmark', label: 'Programmes' },
      { to: '/admin/setup/students', icon: 'bi-mortarboard', label: 'Students' },
      { to: '/admin/setup/users', icon: 'bi-people', label: 'Users' },
    ],
  },
  {
    section: 'Certificates',
    items: [
      { to: '/admin/certificates', icon: 'bi-file-earmark-pdf', label: 'Certificates', end: true },
      { to: '/admin/certificates/issue', icon: 'bi-box-arrow-up-right', label: 'Issue Certificate' },
      { to: '/admin/certificates/verify', icon: 'bi-patch-check', label: 'Verify Certificate' },
    ],
  },
  {
    section: 'Reports',
    items: [
      { to: '/admin/reports/statistics', icon: 'bi-bar-chart-line', label: 'Statistics' },
      { to: '/admin/reports/online-verifications', icon: 'bi-qr-code-scan', label: 'Online Checks' },
      { to: '/admin/reports/user-activity', icon: 'bi-clock-history', label: 'User Activity' },
    ],
  },
  { section: 'System', items: [{ to: '/admin/system/backups', icon: 'bi-database-check', label: 'Backups' }] },
];

const clientNav = [
  { section: 'Dashboard', items: [{ to: '/client/dashboard', icon: 'bi-speedometer2', label: 'Dashboard' }] },
  {
    section: 'Certificates',
    items: [
      { to: '/client/certificates', icon: 'bi-file-earmark-pdf', label: 'Certificates', end: true },
      { to: '/client/certificates/issue', icon: 'bi-box-arrow-up-right', label: 'Issue Certificate' },
      { to: '/client/certificates/verify', icon: 'bi-patch-check', label: 'Verify Certificate' },
    ],
  },
];

export default function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);   // mobile drawer
  const [collapsed, setCollapsed] = useState(false);       // desktop mini sidebar
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);

  const nav = user.isAdmin ? adminNav : clientNav;
  const base = user.isAdmin ? '/admin' : '/client';
  const [search, setSearch] = useState('');

  const findStudent = (e) => {
    e.preventDefault();
    const id = search.trim();
    if (!/^\d{1,10}$/.test(id)) return;
    setSearch('');
    navigate(`${base}/students/${id}`);
  };

  // Close the mobile drawer after navigating
  useEffect(() => { setSidebarOpen(false); }, [location.pathname]);

  useEffect(() => {
    const onClick = (e) => { if (menuRef.current && !menuRef.current.contains(e.target)) setMenuOpen(false); };
    document.addEventListener('mousedown', onClick);
    return () => document.removeEventListener('mousedown', onClick);
  }, []);

  const toggleSidebar = () => {
    if (window.matchMedia('(max-width: 991.98px)').matches) setSidebarOpen((o) => !o);
    else setCollapsed((c) => !c);
  };

  const signOut = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  const initials = (user.fullName || '?').split(/\s+/).map((p) => p[0]).slice(0, 2).join('').toUpperCase();

  return (
    <div className={`app-shell ${collapsed ? 'sidebar-collapsed' : ''} ${sidebarOpen ? 'sidebar-open' : ''}`}>
      <aside className="sidebar" aria-label="Main navigation">
        <div className="sidebar-brand">
          <img src={logo} alt="University of Education, Winneba" />
        </div>
        <nav className="sidebar-nav">
          {nav.map((group) => (
            <div key={group.section} className="nav-group">
              <div className="nav-section">{group.section}</div>
              {group.items.map((item) => (
                <NavLink key={item.to} to={item.to} end={item.end} className="nav-item" title={item.label}>
                  <i className={`bi ${item.icon}`} />
                  <span>{item.label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
      </aside>
      <div className="sidebar-scrim" onClick={() => setSidebarOpen(false)} />

      <div className="main">
        <header className="topbar">
          <button type="button" className="btn btn-link topbar-toggle" onClick={toggleSidebar} aria-label="Toggle navigation">
            <i className="bi bi-list" />
          </button>
          <div className="topbar-title">UEW - Certificate Management System</div>
          <form className="topbar-search" role="search" onSubmit={findStudent}>
            <i className="bi bi-search" aria-hidden="true" />
            <input type="search" className="form-control form-control-sm" inputMode="numeric" placeholder="Find student by ID"
                   aria-label="Find a student by ID" value={search} onChange={(e) => setSearch(e.target.value.replace(/\D/g, ''))} />
          </form>
          <div className="user-menu" ref={menuRef}>
            <button type="button" className="user-button" onClick={() => setMenuOpen((o) => !o)} aria-expanded={menuOpen}>
              <span className="avatar">{initials}</span>
              <span className="d-none d-md-inline text-start">
                <span className="d-block user-name">{user.fullName}</span>
                <span className="d-block user-role">{user.isAdmin ? 'Administrator' : 'Client'}</span>
              </span>
              <i className="bi bi-chevron-down small" />
            </button>
            {menuOpen && (
              <div className="dropdown-menu dropdown-menu-end show user-dropdown">
                <div className="dropdown-header">Signed in as <strong>{user.userId}</strong></div>
                <NavLink to={`${base}/account`} className="dropdown-item" onClick={() => setMenuOpen(false)}>
                  <i className="bi bi-person-gear me-2" />My account
                </NavLink>
                <button type="button" className="dropdown-item" onClick={signOut}>
                  <i className="bi bi-box-arrow-right me-2" />Sign out
                </button>
              </div>
            )}
          </div>
        </header>

        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
