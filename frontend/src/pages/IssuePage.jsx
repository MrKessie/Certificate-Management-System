import CertificateActionPage from '../components/CertificateActionPage';
import { api } from '../api/endpoints';
import { formatDate } from '../utils';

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
