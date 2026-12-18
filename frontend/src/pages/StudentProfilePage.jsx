import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { postForm } from '../api/client';
import { api } from '../api/endpoints';
import { useAuth } from '../auth';
import { alertError, alertSuccess, formatDate, useFetch } from '../utils';
import { CertificateStatusBadge, statusLabel } from '../certificateStatus';
import CertificateStatusDrawer from '../components/CertificateStatusDrawer';
import Drawer from '../components/Drawer';
import { Card, Field, IconButton, PageHeader, SubmitButton } from '../components/ui';

const outcomeBadge = {
  SENT: 'text-bg-success',
  FAILED: 'text-bg-danger',
  SKIPPED: 'bg-secondary-subtle text-secondary-emphasis',
};

function Empty({ children }) {
  return <p className="text-muted mb-0">{children}</p>;
}

function ContactDrawer({ show, student, onClose, onSaved }) {
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [busy, setBusy] = useState(false);
  useEffect(() => {
    if (show) { setEmail(student.email || ''); setPhone(student.phone || ''); }
  }, [show, student]);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(api.student.contact(student.studentId), { email: email.trim(), phone: phone.trim() });
      onClose();
      onSaved();
      alertSuccess('Saved', result.message);
    } catch (err) {
      alertError('Not saved', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Drawer show={show} onClose={onClose} title="Contact details">
      <form onSubmit={submit}>
        <Field id="contact-email" label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)}
               maxLength={120} hint="Used to tell the student when the certificate is ready." />
        <Field id="contact-phone" label="Phone" type="tel" value={phone} onChange={(e) => setPhone(e.target.value)}
               maxLength={30} placeholder="e.g. 0241234567" hint="Used for SMS." />
        <div className="drawer-actions">
          <button type="button" className="btn btn-light" onClick={onClose}>Cancel</button>
          <SubmitButton busy={busy}>Save</SubmitButton>
        </div>
      </form>
    </Drawer>
  );
}

export default function StudentProfilePage() {
  const { studentId } = useParams();
  const { user } = useAuth();
  const base = user.isAdmin ? '/admin' : '/client';
  const { data, loading, error, reload } = useFetch(api.student.profile(studentId), null);
  const [statusFor, setStatusFor] = useState(null);
  const [contactOpen, setContactOpen] = useState(false);

  if (loading && !data) {
    return <div className="py-5 text-center"><span className="spinner-border text-primary" role="status" aria-label="Loading" /></div>;
  }
  if (error) {
    return (
      <>
        <PageHeader title="Student" trail={['Students', studentId]} />
        <div className="alert alert-warning">{error.status === 404 ? `No student has ID ${studentId}.` : error.message}</div>
      </>
    );
  }
  if (!data) return null;

  const { student, certificates, statusHistory, issues, verifications, notifications } = data;

  return (
    <>
      <PageHeader
        title={student.studentName}
        trail={['Students', String(student.studentId)]}
        actions={user.isAdmin && <Link to="/admin/setup/students" className="btn btn-outline-primary"><i className="bi bi-list-ul me-2" />All students</Link>}
      />

      <div className="row g-4">
        <div className="col-xl-4">
          <Card title="Student" actions={<IconButton icon="bi-pencil" label="Edit contact details" variant="outline-primary" onClick={() => setContactOpen(true)} />}>
            <dl className="profile-details mb-0">
              <dt>Student ID</dt><dd>{student.studentId}</dd>
              <dt>Programme</dt><dd>{student.programme?.programmeName || '—'}</dd>
              <dt>Department</dt><dd>{student.department?.departmentName || '—'}</dd>
              <dt>Faculty</dt><dd>{student.faculty?.facultyName || '—'}</dd>
              <dt>Academic year</dt><dd>{student.academicYear?.academicYear || '—'}</dd>
              <dt>Email</dt><dd>{student.email || <span className="text-muted">Not recorded</span>}</dd>
              <dt>Phone</dt><dd>{student.phone || <span className="text-muted">Not recorded</span>}</dd>
            </dl>
          </Card>
        </div>

        <div className="col-xl-8">
          <Card title="Certificates">
            {certificates.length === 0 ? <Empty>No certificate has been added for this student yet.</Empty> : (
              <div className="table-responsive">
                <table className="table align-middle mb-0">
                  <thead><tr><th>ID</th><th>Programme</th><th>Class</th><th>Status</th><th>Code</th><th>Added</th><th>Action</th></tr></thead>
                  <tbody>
                    {certificates.map((c) => (
                      <tr key={c.certificateId}>
                        <td>{c.certificateId}</td>
                        <td>{c.programme?.programmeName}</td>
                        <td>{c.graduateClass || <span className="text-muted">—</span>}</td>
                        <td><CertificateStatusBadge status={c.status} /></td>
                        <td><code className="text-nowrap">{c.verificationCode}</code></td>
                        <td>{formatDate(c.dateAdded)}</td>
                        <td>
                          <div className="d-flex gap-1">
                            <IconButton icon="bi-arrow-left-right" label="Change status" variant="outline-primary" onClick={() => setStatusFor(c)} />
                            <a className="btn btn-sm btn-outline-secondary icon-btn" href={api.certificate.file(c.certificateId)} target="_blank" rel="noreferrer" title="View PDF" aria-label="View PDF"><i className="bi bi-file-earmark-pdf" /></a>
                            <a className="btn btn-sm btn-outline-secondary icon-btn" href={api.certificate.printCopy(c.certificateId)} target="_blank" rel="noreferrer" title="Print copy with QR code" aria-label="Print copy with QR code"><i className="bi bi-qr-code" /></a>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Card>

          <Card title="Status history">
            {statusHistory.length === 0 ? <Empty>No changes recorded yet.</Empty> : (
              <ul className="timeline">
                {statusHistory.map((h) => (
                  <li key={h.id}>
                    <div className="timeline-date">{formatDate(h.changedAt)}</div>
                    <div>
                      Certificate {h.certificateId}: {h.fromStatus ? <>{statusLabel(h.fromStatus)} → </> : null}
                      <strong>{statusLabel(h.toStatus)}</strong>
                      {h.changedByName && <span className="text-muted"> by {h.changedByName}</span>}
                    </div>
                    {h.note && <div className="small text-muted">{h.note}</div>}
                  </li>
                ))}
              </ul>
            )}
          </Card>
        </div>

        <div className="col-lg-6">
          <Card title="Collection" actions={<Link to={`${base}/certificates/issue`} className="btn btn-sm btn-outline-primary">Issue certificate</Link>}>
            {issues.length === 0 ? <Empty>Not collected yet.</Empty> : (
              <table className="table mb-0">
                <thead><tr><th>Collected by</th><th>Issued by</th><th>Date</th></tr></thead>
                <tbody>
                  {issues.map((i) => (
                    <tr key={i.issueId}><td>{i.collectorName}</td><td>{i.issuedBy || '—'}</td><td>{formatDate(i.dateIssued)}</td></tr>
                  ))}
                </tbody>
              </table>
            )}
          </Card>
        </div>

        <div className="col-lg-6">
          <Card title="Verifications">
            {verifications.length === 0 ? <Empty>No one has verified this student’s certificate yet.</Empty> : (
              <table className="table mb-0">
                <thead><tr><th>Organisation</th><th>How</th><th>Date</th></tr></thead>
                <tbody>
                  {verifications.map((v, i) => (
                    <tr key={i}>
                      <td>{v.organization || <span className="text-muted">Not given</span>}{v.person && <div className="small text-muted">{v.person}</div>}</td>
                      <td>{v.kind === 'online' ? <span className="badge text-bg-light"><i className="bi bi-qr-code-scan me-1" />Online</span> : <>Staff{v.by && <div className="small text-muted">{v.by}</div>}</>}</td>
                      <td>{formatDate(v.date)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </Card>
        </div>

        <div className="col-12">
          <Card title="Messages to the student">
            {notifications.length === 0 ? <Empty>No messages yet. The student is told by email and SMS when a certificate is marked ready for collection.</Empty> : (
              <div className="table-responsive">
                <table className="table mb-0">
                  <thead><tr><th>Date</th><th>Channel</th><th>To</th><th>Result</th><th>Message</th></tr></thead>
                  <tbody>
                    {notifications.map((n) => (
                      <tr key={n.id}>
                        <td className="text-nowrap">{formatDate(n.createdAt)}</td>
                        <td>{n.channel === 'EMAIL' ? 'Email' : 'SMS'}</td>
                        <td>{n.recipient || '—'}</td>
                        <td><span className={`badge ${outcomeBadge[n.outcome] || 'text-bg-light'}`}>{n.outcome.charAt(0) + n.outcome.slice(1).toLowerCase()}</span>
                          {n.detail && <div className="small text-muted">{n.detail}</div>}</td>
                        <td className="small message-cell">{n.message}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Card>
        </div>
      </div>

      {/* Messages go out in the background, so look again a moment later */}
      <CertificateStatusDrawer certificate={statusFor} onClose={() => setStatusFor(null)}
                               onChanged={() => { reload(); setTimeout(reload, 2000); }} />
      <ContactDrawer show={contactOpen} student={student} onClose={() => setContactOpen(false)} onSaved={reload} />
    </>
  );
}
