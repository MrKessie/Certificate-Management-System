import { useEffect, useState } from 'react';
import { postForm } from '../api/client';
import { api } from '../api/endpoints';
import { alertError, alertSuccess } from '../utils';
import { certificateStatuses, CertificateStatusBadge } from '../certificateStatus';
import Drawer from './Drawer';
import { Field, SubmitButton } from './ui';

/** Drawer to move a certificate to another status. certificate: { certificateId, studentName, status } or null. */
export default function CertificateStatusDrawer({ certificate, onClose, onChanged }) {
  const [status, setStatus] = useState('');
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (certificate) {
      // Suggest the next stage
      const index = certificateStatuses.findIndex((s) => s.value === certificate.status);
      setStatus(certificateStatuses[Math.min(index + 1, certificateStatuses.length - 1)]?.value || '');
      setNote('');
    }
  }, [certificate]);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(api.certificate.status(certificate.certificateId), { status, note: note.trim() });
      onClose();
      onChanged();
      alertSuccess(result.changed ? 'Status changed' : 'No change', result.message);
    } catch (err) {
      alertError('Could not change the status', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Drawer show={!!certificate} onClose={onClose} title="Change status">
      {certificate && (
        <form onSubmit={submit}>
          <p className="mb-1"><strong>{certificate.studentName}</strong></p>
          <p className="text-muted small">Certificate {certificate.certificateId} · now <CertificateStatusBadge status={certificate.status} /></p>
          <Field id="status-new" label="New status" type="select" required value={status}
                 onChange={(e) => setStatus(e.target.value)}
                 options={certificateStatuses.map((s) => ({ value: s.value, label: s.label }))} />
          {status === 'READY' && (
            <div className="alert alert-info small py-2">
              <i className="bi bi-bell me-1" />The student will be told by email and SMS (where their details are on record and
              the server is set up to send them).
            </div>
          )}
          <div className="mb-3">
            <label htmlFor="status-note" className="form-label">Note <span className="text-muted">(optional)</span></label>
            <textarea id="status-note" className="form-control" rows={3} maxLength={500} value={note}
                      onChange={(e) => setNote(e.target.value)} placeholder="e.g. Signed by the Registrar" />
          </div>
          <div className="drawer-actions">
            <button type="button" className="btn btn-light" onClick={onClose}>Cancel</button>
            <SubmitButton busy={busy}>Save status</SubmitButton>
          </div>
        </form>
      )}
    </Drawer>
  );
}
