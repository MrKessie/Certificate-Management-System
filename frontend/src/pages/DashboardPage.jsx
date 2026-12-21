import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth';
import { api } from '../api/endpoints';
import { useFetch } from '../utils';
import { Card, PageHeader } from '../components/ui';
import Chart from '../components/Chart';
import { certificateStatuses } from '../certificateStatus';

const monthName = (ym, long) => new Date(`${ym}-01T00:00:00`).toLocaleDateString(undefined,
  long ? { month: 'long', year: 'numeric' } : { month: 'short' });

const trendSeries = [
  { key: 'certificatesAdded', name: 'Added' },
  { key: 'issued', name: 'Collected' },
];

function DashboardCharts({ stats }) {
  const [table, setTable] = useState(false);
  const monthly = stats.monthly || [];
  const counts = stats.statusCounts || {};
  if (!stats.statusCounts) return null;

  return (
    <div className="row g-4 mt-1">
      <div className="col-xl-7">
        <Card title="Certificates over the last 12 months" actions={(
          <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setTable((t) => !t)} aria-pressed={table}>
            <i className={`bi ${table ? 'bi-graph-up' : 'bi-table'} me-1`} />{table ? 'Show chart' : 'Show table'}
          </button>
        )}>
          {table ? (
            <div className="table-responsive">
              <table className="table table-sm mb-0">
                <thead><tr><th>Month</th>{trendSeries.map((s) => <th key={s.key} className="text-end">{s.name}</th>)}</tr></thead>
                <tbody>
                  {monthly.map((m) => (
                    <tr key={m.month}><td>{monthName(m.month, true)}</td>
                      {trendSeries.map((s) => <td key={s.key} className="text-end">{(m[s.key] ?? 0).toLocaleString()}</td>)}</tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <Chart type="line" height={280} unit="certificates"
                   categories={monthly.map((m) => monthName(m.month))}
                   series={trendSeries.map((s) => ({ name: s.name, data: monthly.map((m) => m[s.key] ?? 0) }))}
                   ariaLabel="Certificates added and collected per month over the last 12 months" />
          )}
        </Card>
      </div>
      <div className="col-xl-5">
        <Card title="Where the certificates are now">
          <Chart horizontal valueLabels height={280} unit="certificates"
                 categories={certificateStatuses.map((s) => s.label)}
                 series={[{ name: 'Certificates', data: certificateStatuses.map((s) => counts[s.value] ?? 0) }]}
                 ariaLabel="Certificates by status" />
        </Card>
      </div>
    </div>
  );
}

const adminCards = [
  { key: 'readyForCollection', label: 'Ready for Collection', icon: 'bi-bell', gradient: 'gradient-4', to: '/admin/certificates' },
  { key: 'inProgress', label: 'Being Prepared', icon: 'bi-hourglass-split', gradient: 'gradient-5', to: '/admin/certificates' },
  { key: 'certificates', label: 'Certificates', icon: 'bi-file-earmark-pdf', gradient: 'gradient-1', to: '/admin/certificates' },
  { key: 'issuedCertificates', label: 'Certificates Issued', icon: 'bi-box-arrow-up-right', gradient: 'gradient-2', to: '/admin/certificates/issue' },
  { key: 'verifiedCertificates', label: 'Certificates Verified', icon: 'bi-patch-check', gradient: 'gradient-3', to: '/admin/certificates/verify' },
  { key: 'students', label: 'Students', icon: 'bi-mortarboard', gradient: 'gradient-4', to: '/admin/setup/students' },
  { key: 'faculties', label: 'Faculties', icon: 'bi-bank', gradient: 'gradient-5', to: '/admin/setup/faculties' },
  { key: 'departments', label: 'Departments', icon: 'bi-diagram-3', gradient: 'gradient-1', to: '/admin/setup/departments' },
  { key: 'programmes', label: 'Programmes', icon: 'bi-journal-bookmark', gradient: 'gradient-2', to: '/admin/setup/programmes' },
  { key: 'academicYears', label: 'Academic Years', icon: 'bi-calendar3', gradient: 'gradient-3', to: '/admin/setup/academic-years' },
  { key: 'users', label: 'Users', icon: 'bi-people', gradient: 'gradient-6', to: '/admin/setup/users' },
];

const clientCards = [
  { key: 'readyForCollection', label: 'Ready for Collection', icon: 'bi-bell', gradient: 'gradient-4', to: '/client/certificates' },
  { key: 'inProgress', label: 'Being Prepared', icon: 'bi-hourglass-split', gradient: 'gradient-5', to: '/client/certificates' },
  { key: 'certificates', label: 'Certificates', icon: 'bi-file-earmark-pdf', gradient: 'gradient-1', to: '/client/certificates' },
  { key: 'issuedCertificates', label: 'Certificates Issued', icon: 'bi-box-arrow-up-right', gradient: 'gradient-2', to: '/client/certificates/issue' },
  { key: 'verifiedCertificates', label: 'Certificates Verified', icon: 'bi-patch-check', gradient: 'gradient-3', to: '/client/certificates/verify' },
  { key: 'students', label: 'Students', icon: 'bi-mortarboard', gradient: 'gradient-4' },
];

export default function DashboardPage() {
  const { user } = useAuth();
  const { data: stats, loading, error } = useFetch(api.dashboardStats, {});
  const cards = user.isAdmin ? adminCards : clientCards;
  const today = new Date().toLocaleDateString(undefined, { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });

  return (
    <>
      <PageHeader title={`Welcome, ${user.fullName}`} trail={['Dashboard', today]} />
      {error && <div className="alert alert-warning">Could not load the totals: {error.message}</div>}
      <div className="row g-4">
        {cards.map((card) => {
          const body = (
            <div className="card-body">
              <div className="stat-label">{card.label}</div>
              <div className="stat-value mt-2">
                {loading ? <span className="spinner-border spinner-border-sm" /> : (stats[card.key] ?? 0).toLocaleString()}
              </div>
              <i className={`bi ${card.icon} stat-icon`} />
            </div>
          );
          return (
            <div key={card.key} className="col-sm-6 col-xl-4">
              <div className={`card stat-card ${card.gradient}`}>
                {card.to ? <Link to={card.to}>{body}</Link> : body}
              </div>
            </div>
          );
        })}
      </div>
      {!loading && !error && <DashboardCharts stats={stats} />}
    </>
  );
}
