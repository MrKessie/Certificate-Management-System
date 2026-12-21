import { useMemo, useState } from 'react';
import { request } from '../api/client';
import { api } from '../api/endpoints';
import { alertError, downloadResponse, useFetch } from '../utils';
import { Card, PageHeader, StatTiles } from '../components/ui';
import Chart from '../components/Chart';

const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

function presetRange(preset) {
  const today = new Date();
  if (preset === 'year') return [iso(new Date(today.getFullYear(), 0, 1)), iso(today)];
  if (preset === '24m') return [iso(new Date(today.getFullYear(), today.getMonth() - 23, 1)), iso(today)];
  return [iso(new Date(today.getFullYear(), today.getMonth() - 11, 1)), iso(today)];
}

const monthLabel = (ym, long) => new Date(`${ym}-01T00:00:00`).toLocaleDateString(undefined,
  long ? { month: 'long', year: 'numeric' } : { month: 'short' });

const series = [
  { key: 'certificatesAdded', title: 'Certificates added', unit: 'certificates' },
  { key: 'issued', title: 'Certificates collected', unit: 'collections' },
  { key: 'staffVerifications', title: 'Verified by staff', unit: 'verifications' },
  { key: 'onlineVerifications', title: 'Verified online', unit: 'checks' },
];

export default function ReportsPage() {
  const [range, setRange] = useState(() => presetRange('12m'));
  const [preset, setPreset] = useState('12m');
  const [showTable, setShowTable] = useState(false);
  const [exporting, setExporting] = useState(false);
  const [orgTable, setOrgTable] = useState(false);
  const [from, to] = range;
  const { data, loading, error } = useFetch(api.reports.summary(from, to), null);

  const choosePreset = (p) => { setPreset(p); setRange(presetRange(p)); };
  const setDate = (i) => (e) => {
    if (!e.target.value) return;
    setPreset('custom');
    setRange((r) => (i === 0 ? [e.target.value, r[1]] : [r[0], e.target.value]));
  };

  const exportExcel = async () => {
    setExporting(true);
    try {
      const response = await request(api.reports.export(from, to), { raw: true });
      await downloadResponse(response, `certificate-report-${from}-to-${to}.xlsx`);
    } catch (err) {
      alertError('Export failed', err.message);
    } finally {
      setExporting(false);
    }
  };

  const monthly = data?.monthly || [];
  const months = useMemo(() => monthly.map((m) => monthLabel(m.month)), [monthly]);

  const t = data?.totals || {};

  return (
    <>
      <PageHeader
        title="Statistics"
        trail={['Reports', 'Statistics']}
        actions={(
          <button type="button" className="btn btn-primary" onClick={exportExcel} disabled={exporting || !data}>
            {exporting ? <span className="spinner-border spinner-border-sm me-2" /> : <i className="bi bi-file-earmark-excel me-2" />}
            Export to Excel
          </button>
        )}
      />

      {/* Filters: one row above all the charts */}
      <div className="report-filters">
        <div className="btn-group" role="group" aria-label="Date range">
          {[['12m', 'Last 12 months'], ['year', 'This year'], ['24m', 'Last 24 months']].map(([key, label]) => (
            <button key={key} type="button" className={`btn btn-sm ${preset === key ? 'btn-primary' : 'btn-outline-primary'}`}
                    onClick={() => choosePreset(key)} aria-pressed={preset === key}>{label}</button>
          ))}
        </div>
        <label className="d-flex align-items-center gap-2 small mb-0">From
          <input type="date" className="form-control form-control-sm" value={from} max={to} onChange={setDate(0)} />
        </label>
        <label className="d-flex align-items-center gap-2 small mb-0">To
          <input type="date" className="form-control form-control-sm" value={to} min={from} onChange={setDate(1)} />
        </label>
        {loading && <span className="spinner-border spinner-border-sm text-primary" role="status" aria-label="Loading" />}
      </div>

      {error && <div className="alert alert-warning">Could not load the statistics: {error.message}</div>}

      {data && (
        <>
          <StatTiles stats={[
            { label: 'Certificates added', value: t.certificatesAdded ?? 0, icon: 'bi-file-earmark-plus' },
            { label: 'Collected', value: t.issued ?? 0, icon: 'bi-box-arrow-up-right', tone: 'success' },
            { label: 'Verified by staff', value: t.staffVerifications ?? 0, icon: 'bi-patch-check', tone: 'info' },
            { label: 'Verified online', value: t.onlineVerifications ?? 0, icon: 'bi-qr-code-scan', tone: 'info',
              note: t.onlineNotFound ? `${t.onlineNotFound.toLocaleString()} unknown code(s) entered` : null },
          ]} />

          <Card title="Activity by month" actions={(
            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setShowTable((s) => !s)} aria-pressed={showTable}>
              <i className={`bi ${showTable ? 'bi-bar-chart' : 'bi-table'} me-1`} />{showTable ? 'Show charts' : 'Show table'}
            </button>
          )}>
            {showTable ? (
              <div className="table-responsive">
                <table className="table table-sm mb-0">
                  <thead><tr><th>Month</th>{series.map((s) => <th key={s.key} className="text-end">{s.title}</th>)}</tr></thead>
                  <tbody>
                    {monthly.map((m) => (
                      <tr key={m.month}><td>{monthLabel(m.month, true)}</td>
                        {series.map((s) => <td key={s.key} className="text-end">{m[s.key].toLocaleString()}</td>)}</tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="row g-4">
                {series.map((s) => (
                  <div key={s.key} className="col-lg-6">
                    <h3 className="chart-title">{s.title}</h3>
                    <Chart series={[{ name: s.title, data: monthly.map((m) => m[s.key]) }]} categories={months}
                           unit={s.unit} height={220} ariaLabel={`${s.title} by month`} />
                  </div>
                ))}
              </div>
            )}
          </Card>

          <div className="row g-4">
            <div className="col-lg-6">
              <Card title="Certificates by status today">
                <Chart horizontal valueLabels height={60 + data.statusCounts.length * 40}
                       series={[{ name: 'Certificates', data: data.statusCounts.map((s) => s.count) }]}
                       categories={data.statusCounts.map((s) => s.label)} unit="certificates"
                       ariaLabel="Certificates by status" />
              </Card>
            </div>
            <div className="col-lg-6">
              <Card title="Not yet collected, by faculty">
                {data.pendingByFaculty.length === 0 ? (
                  <p className="text-muted mb-0">Every certificate has been collected.</p>
                ) : (
                  <Chart horizontal valueLabels height={60 + data.pendingByFaculty.length * 40}
                         series={[{ name: 'Not collected', data: data.pendingByFaculty.map((f) => f.count) }]}
                         categories={data.pendingByFaculty.map((f) => f.faculty)} unit="certificates"
                         ariaLabel="Certificates not yet collected, by faculty" />
                )}
              </Card>
            </div>
          </div>

          <Card title="Organisations that verified most" actions={data.topOrganizations.length > 0 && (
            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setOrgTable((s) => !s)} aria-pressed={orgTable}>
              <i className={`bi ${orgTable ? 'bi-bar-chart' : 'bi-table'} me-1`} />{orgTable ? 'Show chart' : 'Show table'}
            </button>
          )}>
            {data.topOrganizations.length === 0 ? (
              <p className="text-muted mb-0">No verifications with an organisation name in these dates.</p>
            ) : !orgTable ? (
              <Chart horizontal stacked height={80 + data.topOrganizations.length * 36}
                     series={[
                       { name: 'By staff', data: data.topOrganizations.map((o) => o.staff) },
                       { name: 'Online', data: data.topOrganizations.map((o) => o.online) },
                     ]}
                     categories={data.topOrganizations.map((o) => o.organization)} unit="verifications"
                     ariaLabel="Verifications by organisation, by staff and online" />
            ) : (
              <div className="table-responsive">
                <table className="table mb-0">
                  <thead><tr><th>Organisation</th><th className="text-end">By staff</th><th className="text-end">Online</th><th className="text-end">Total</th></tr></thead>
                  <tbody>
                    {data.topOrganizations.map((o) => (
                      <tr key={o.organization}><td>{o.organization}</td><td className="text-end">{o.staff}</td>
                        <td className="text-end">{o.online}</td><td className="text-end fw-semibold">{o.total}</td></tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Card>
        </>
      )}
    </>
  );
}
