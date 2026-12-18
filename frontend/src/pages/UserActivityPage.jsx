import { useState } from 'react';
import { api } from '../api/endpoints';
import { request } from '../api/client';
import { alertError, downloadResponse, formatDate, useFetch } from '../utils';
import DataTable from '../components/DataTable';
import { Card, Field, PageHeader, SubmitButton } from '../components/ui';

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

      <Card title="Activity Log">
        <DataTable columns={columns} rows={rows} rowKey={(r) => r.id} loading={loading} error={error}
                   defaultSort={{ key: 'timestamp', dir: 'desc' }} emptyText="No activity has been recorded yet." />
      </Card>
    </>
  );
}
