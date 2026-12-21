import CertificateActionPage from '../components/CertificateActionPage';
import { api } from '../api/endpoints';
import { formatDate } from '../utils';

// ---------- Stat tiles ----------
const startOfDay = () => { const d = new Date(); d.setHours(0, 0, 0, 0); return d; };
const startOfMonth = () => new Date(new Date().getFullYear(), new Date().getMonth(), 1);
const since = (rows, dateOf, from) => rows.filter((r) => dateOf(r) && new Date(dateOf(r)) >= from).length;
function verifyStats(rows) {
  const dateOf = (r) => r.dateVerified;
  const counts = new Map();
  rows.forEach((r) => { const o = r.organization?.trim(); if (o) counts.set(o, (counts.get(o) || 0) + 1); });
  const [top, topCount] = [...counts.entries()].sort((a, b) => b[1] - a[1])[0] || [];
  return [
    { label: 'Verified in total', value: rows.length, icon: 'bi-patch-check' },
    { label: 'Verified this month', value: since(rows, dateOf, startOfMonth()), icon: 'bi-calendar-month', tone: 'info',
      note: `${since(rows, dateOf, startOfDay()).toLocaleString()} today` },
    { label: 'Organisations', value: counts.size, icon: 'bi-building', tone: 'success', note: 'That asked for a check' },
    { label: 'Most frequent organisation', value: top || '—', icon: 'bi-trophy', tone: 'warning',
      note: top ? `${topCount.toLocaleString()} verification${topCount === 1 ? '' : 's'}` : 'None yet' },
  ];
}

const config = {
  title: 'Verify Certificate',
  verb: 'Verify',
  singleLabel: 'Single Verification',
  bulkLabel: 'Bulk Verification',
  signatureLabel: 'Signature',
  fields: [
    { name: 'employer', label: 'Employer Name' },
    { name: 'organization', label: 'Organization' },
  ],
  singleUrl: api.verify.single,
  bulkUrl: api.verify.bulk,
  bulkHint: 'Excel columns: A student ID, B (ignored), C employer, D organization. Every row is read, so do not include a header row.',
  printTitle: 'Verified Certificates',
  listUrl: api.verify.list,
  removeUrl: api.verify.remove,
  recordName: 'Verification record',
  recordsTitle: 'Verified Certificates',
  emptyText: 'No certificates have been verified yet.',
  idOf: (r) => r.verificationId,
  stats: verifyStats,
  chart: { title: 'Certificates verified in the last 12 months', name: 'Verified', unit: 'verifications', dateOf: (r) => r.dateVerified },
  defaultSort: { key: 'dateVerified', dir: 'desc' },
  columns: [
    { key: 'verificationId', label: 'Verification ID' },
    { key: 'studentId', label: 'Student ID', value: (r) => r.student?.studentId ?? '' },
    { key: 'studentName', label: 'Student Name', value: (r) => r.student?.studentName ?? '' },
    { key: 'verifiedBy', label: 'Verified By', value: (r) => r.userId?.fullName ?? '' },
    { key: 'employer', label: 'Employer' },
    { key: 'organization', label: 'Organization' },
    { key: 'dateVerified', label: 'Date Verified', render: (r) => formatDate(r.dateVerified) },
  ],
};

export default function VerifyPage() {
  return <CertificateActionPage config={config} />;
}
