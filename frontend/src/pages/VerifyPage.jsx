import CertificateActionPage from '../components/CertificateActionPage';
import { api } from '../api/endpoints';
import { formatDate } from '../utils';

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
