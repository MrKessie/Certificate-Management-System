// The stages of a paper certificate, in order (same as CertificateStatus.java).
export const certificateStatuses = [
  { value: 'REQUESTED', label: 'Requested', badge: 'text-bg-secondary', icon: 'bi-inbox' },
  { value: 'PRINTED', label: 'Printed', badge: 'text-bg-info', icon: 'bi-printer' },
  { value: 'SIGNED', label: 'Signed', badge: 'text-bg-primary', icon: 'bi-pen' },
  { value: 'READY', label: 'Ready for collection', badge: 'text-bg-warning', icon: 'bi-bell' },
  { value: 'COLLECTED', label: 'Collected', badge: 'text-bg-success', icon: 'bi-check2-circle' },
];

const byValue = Object.fromEntries(certificateStatuses.map((s) => [s.value, s]));

export const statusLabel = (value) => byValue[value]?.label ?? value ?? '';

export function CertificateStatusBadge({ status }) {
  const s = byValue[status];
  if (!s) return <span className="badge rounded-pill text-bg-light">Unknown</span>;
  return <span className={`badge rounded-pill ${s.badge}`}><i className={`bi ${s.icon} me-1`} />{s.label}</span>;
}
