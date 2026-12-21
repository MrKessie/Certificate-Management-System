import { useMemo, useState } from 'react';
import { api } from '../api/endpoints';
import { request } from '../api/client';
import { alertError, downloadResponse, formatDate, useFetch } from '../utils';
import DataTable from '../components/DataTable';
import { Card, Field, PageHeader, SubmitButton } from '../components/ui';
import Chart, { countBy, lastDays } from '../components/Chart';

/** Daily activity for the last 30 days and the actions recorded most often. */
function ActivityCharts({ rows }) {
  const days = useMemo(() => lastDays(30), []);
  const perDay = useMemo(() => countBy(days, rows, (r) => r.timestamp, true), [days, rows]);
  const topActions = useMemo(() => {
    const counts = {};
    rows.forEach((r) => { counts[r.action] = (counts[r.action] || 0) + 1; });
    return Object.entries(counts).sort((a, b) => b[1] - a[1]).slice(0, 8);
  }, [rows]);
  if (rows.length === 0) return null;

  return (
    <div className="row g-4">
      <div className="col-xl-7">
        <Card title="Activity in the last 30 days">
          <Chart series={[{ name: 'Actions', data: perDay }]} categories={days.map((d) => d.label)} height={260}
                 unit="actions" ariaLabel="Actions recorded per day over the last 30 days" />
        </Card>
      </div>
      <div className="col-xl-5">
        <Card title="Most common actions">
          <Chart horizontal valueLabels height={60 + topActions.length * 34} unit="times"
                 series={[{ name: 'Recorded', data: topActions.map(([, n]) => n) }]}
                 categories={topActions.map(([a]) => a)} ariaLabel="The actions recorded most often" />
          <p className="chart-note">All time. The table below lists every action.</p>
        </Card>
      </div>
    </div>
  );
}

const columns = [
  { key: 'id', label: 'ID' },
  { key: 'user', label: 'User', value: (r) => r.user?.fullName ?? '' },
  { key: 'action', label: 'Action', render: (r) => <code className="text-body">{r.action}</code>, value: (r) => r.action },
  { key: 'details', label: 'Details', className: 'text-wrap' },
  { key: 'timestamp', label: 'Date', value: (r) => r.timestamp, render: (r) => formatDate(r.timestamp) },
];

// yyyy-MM-dd in local time (toISOString would shift the day in timezones ahead of UTC)
const isoDay = (date) => [date.getFullYear(), date.getMonth() + 1, date.getDate()]
  .map((n, i) => String(n).padStart(i ? 2 : 4, '0')).join('-');

export default function UserActivityPage() {
  const { data: rows, loading, error } = useFetch(api.activity.list);
  const today = new Date();
  const [from, setFrom] = useState(isoDay(new Date(today.getFullYear(), today.getMonth(), 1)));
  const [to, setTo] = useState(isoDay(today));
  const [busy, setBusy] = useState(false);

  const exportPdf = async (e) => {
    e.preventDefault();
    if (from > to) {
      alertError('Check the dates', 'The start date must be on or before the end date.');
      return;
    }
    setBusy(true);
    try {
      const response = await request(api.activity.exportPdf(from, to), { raw: true });
      await downloadResponse(response, `user-activities-${from}-to-${to}.pdf`);
    } catch (err) {
      alertError('Could not export the report', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader title="User Activity" trail={['Reports', 'User Activity']} />

      <Card title="Export to PDF">
        <form onSubmit={exportPdf} className="row g-3 align-items-end">
          <div className="col-sm-6 col-lg-4">
            <Field id="fromDate" label="Start date" type="date" className="" value={from} max={to} onChange={(e) => setFrom(e.target.value)} required />
          </div>
          <div className="col-sm-6 col-lg-4">
            <Field id="toDate" label="End date" type="date" className="" value={to} min={from} onChange={(e) => setTo(e.target.value)} required />
          </div>
          <div className="col-lg-4">
            <SubmitButton busy={busy} className="btn btn-primary w-100"><i className="bi bi-download me-2" />Download PDF</SubmitButton>
          </div>
        </form>
      </Card>

      {!loading && !error && rows && <ActivityCharts rows={rows} />}

      <Card title="Activity Log">
        <DataTable columns={columns} rows={rows} rowKey={(r) => r.id} loading={loading} error={error}
                   defaultSort={{ key: 'timestamp', dir: 'desc' }} emptyText="No activity has been recorded yet." />
      </Card>
    </>
  );
}
