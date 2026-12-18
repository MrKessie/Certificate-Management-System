import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/endpoints';
import { formatDate, useFetch } from '../utils';
import DataTable from '../components/DataTable';
import { Card, PageHeader } from '../components/ui';

/** Every lookup made on the public verification page. */
export default function OnlineVerificationsPage() {
  const { data: rows, loading, error } = useFetch(api.reports.onlineVerifications);

  const columns = useMemo(() => [
    { key: 'checkedAt', label: 'Date', render: (r) => formatDate(r.checkedAt) },
    { key: 'code', label: 'Code entered', render: (r) => <code>{r.code}</code> },
    {
      key: 'found', label: 'Result', value: (r) => (r.found ? 'Found' : 'Not found'),
      render: (r) => (r.found
        ? <span className="badge text-bg-success"><i className="bi bi-check2 me-1" />Found</span>
        : <span className="badge text-bg-danger"><i className="bi bi-x-lg me-1" />Not found</span>),
    },
    {
      key: 'studentId', label: 'Student', value: (r) => r.studentId ?? '',
      render: (r) => (r.studentId ? <Link to={`/admin/students/${r.studentId}`}>{r.studentId}</Link> : '—'),
    },
    { key: 'organization', label: 'Organisation', value: (r) => r.organization ?? '' },
    { key: 'ipAddress', label: 'IP address' },
  ], []);

  return (
    <>
      <PageHeader title="Online checks" trail={['Reports', 'Online checks']} />
      <Card title="Lookups on the public verification page">
        <p className="text-muted small">
          Employers check certificates at <a href="/verify" target="_blank" rel="noreferrer">/verify</a> by typing the code
          or scanning the QR code on the print copy. Many “not found” lookups from one address may mean someone is guessing codes;
          each address is limited to 30 lookups a minute.
        </p>
        <DataTable columns={columns} rows={rows} rowKey={(r) => r.id} loading={loading} error={error}
                   defaultSort={{ key: 'checkedAt', dir: 'desc' }} emptyText="No one has checked a certificate online yet." />
      </Card>
    </>
  );
}
