import CertificateActionPage from '../components/CertificateActionPage';
import { api } from '../api/endpoints';
import { formatDate } from '../utils';

// ---------- Stat tiles ----------
const startOfDay = () => { const d = new Date(); d.setHours(0, 0, 0, 0); return d; };
const startOfMonth = () => new Date(new Date().getFullYear(), new Date().getMonth(), 1);
const since = (rows, dateOf, from) => rows.filter((r) => dateOf(r) && new Date(dateOf(r)) >= from).length;
function issueStats(rows, user) {
  const dateOf = (r) => r.dateIssued;
  const mine = rows.filter((r) => r.userId?.userId === user.userId).length;
  return [
    { label: 'Issued in total', value: rows.length, icon: 'bi-box-arrow-up-right' },
    { label: 'Issued this month', value: since(rows, dateOf, startOfMonth()), icon: 'bi-calendar-month', tone: 'info' },
    { label: 'Issued today', value: since(rows, dateOf, startOfDay()), icon: 'bi-calendar-day', tone: 'success' },
    { label: 'Issued by you', value: mine, icon: 'bi-person-check', tone: 'warning',
      note: rows.length ? `${Math.round((mine / rows.length) * 100)}% of all issues` : null },
  ];
}

const config = {
  title: 'Issue Certificate',
  verb: 'Issue',
  singleLabel: 'Single Issue',
  bulkLabel: 'Bulk Issue',
  signatureLabel: "Collector's Signature",
  fields: [{ name: 'collectorName', label: 'Collector Name' }],
  singleUrl: api.issue.single,
  bulkUrl: api.issue.bulk,
  bulkHint: 'Excel columns: A student ID, B (ignored), C collector name. Every row is read, so do not include a header row.',
  printTitle: 'Issued Certificates',
  listUrl: api.issue.list,
  removeUrl: api.issue.remove,
  recordName: 'Issue record',
  recordsTitle: 'Issued Certificates',
  emptyText: 'No certificates have been issued yet.',
  idOf: (r) => r.issueId,
  stats: issueStats,
  chart: { title: 'Certificates issued in the last 12 months', name: 'Issued', unit: 'certificates', dateOf: (r) => r.dateIssued },
  defaultSort: { key: 'dateIssued', dir: 'desc' },
  columns: [
    { key: 'issueId', label: 'Issue ID' },
    { key: 'studentId', label: 'Student ID', value: (r) => r.studentId?.studentId ?? '' },
    { key: 'studentName', label: 'Student Name', value: (r) => r.studentId?.studentName ?? '' },
    { key: 'issuedBy', label: 'Issued By', value: (r) => r.userId?.fullName ?? '' },
    { key: 'collectorName', label: 'Collector Name' },
    { key: 'dateIssued', label: 'Date Issued', render: (r) => formatDate(r.dateIssued) },
  ],
};

export default function IssuePage() {
  return <CertificateActionPage config={config} />;
}
