import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { request } from '../api/client';
import { api } from '../api/endpoints';
import { SubmitButton } from '../components/ui';
import PublicShell from '../components/PublicShell';

/** Public page where an employer checks a certificate by its code (typed, or from the QR code). */
export default function PublicVerifyPage() {
  const { code: codeInUrl } = useParams();
  const navigate = useNavigate();
  const [code, setCode] = useState(codeInUrl || '');
  const [organization, setOrganization] = useState('');
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null); // { found, certificate } | { error }

  const check = async (value, org) => {
    setBusy(true);
    setResult(null);
    try {
      setResult(await request(api.publicVerify(value.trim(), org.trim())));
    } catch (err) {
      setResult({ error: err.message });
    } finally {
      setBusy(false);
    }
  };

  // Opened from a QR code: check straight away (once; later checks come from the form)
  useEffect(() => {
    if (codeInUrl) check(codeInUrl, '');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const submit = (e) => {
    e.preventDefault();
    // Keep the address in step with the code, so the result can be bookmarked or shared
    if (codeInUrl !== code.trim()) navigate(`/verify/${encodeURIComponent(code.trim())}`, { replace: true });
    check(code, organization);
  };

  const c = result?.certificate;

  return (
    <PublicShell wide title="Check a certificate"
                 subtitle="Enter the verification code printed on the certificate, or scan its QR code."
                 footer={<Link to="/login" className="text-white-50 small">Staff sign in</Link>}>
      <form onSubmit={submit} className="mb-3">
        <div className="row g-2">
          <div className="col-sm-6">
            <label htmlFor="verify-code" className="form-label">Verification code</label>
            <input id="verify-code" className="form-control form-control-lg text-uppercase code-input" placeholder="XXXX-XXXX"
                   value={code} onChange={(e) => setCode(e.target.value)} required maxLength={20} autoComplete="off"
                   autoFocus={!codeInUrl} />
          </div>
          <div className="col-sm-6">
            <label htmlFor="verify-org" className="form-label">Your organisation <span className="text-muted">(optional)</span></label>
            <input id="verify-org" className="form-control form-control-lg" value={organization}
                   onChange={(e) => setOrganization(e.target.value)} maxLength={150} placeholder="e.g. Ghana Education Service" />
          </div>
        </div>
        <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100 mt-3">Check certificate</SubmitButton>
      </form>

      {result?.error && <div className="alert alert-warning" role="alert">{result.error}</div>}

      {result && !result.error && !result.found && (
        <div className="alert alert-danger verify-result" role="alert">
          <h2 className="h5 mb-1"><i className="bi bi-x-octagon me-2" />No certificate has this code</h2>
          <p className="mb-0">Check the code for typing mistakes. If it is right, the certificate was not issued by the
            University of Education, Winneba, or its record has been withdrawn.</p>
        </div>
      )}

      {c && (
        <div className="alert alert-success verify-result" role="status">
          <h2 className="h5 mb-3"><i className="bi bi-patch-check-fill me-2" />This certificate is genuine</h2>
          <dl className="row mb-0 verify-details">
            <dt className="col-sm-4">Name</dt><dd className="col-sm-8">{c.studentName}</dd>
            <dt className="col-sm-4">Programme</dt><dd className="col-sm-8">{c.programme || '—'}</dd>
            <dt className="col-sm-4">Class</dt><dd className="col-sm-8">{c.graduateClass || '—'}</dd>
            <dt className="col-sm-4">Department</dt><dd className="col-sm-8">{c.department || '—'}</dd>
            {c.faculty && <><dt className="col-sm-4">Faculty</dt><dd className="col-sm-8">{c.faculty}</dd></>}
            <dt className="col-sm-4">Academic year</dt><dd className="col-sm-8">{c.academicYear || '—'}</dd>
            <dt className="col-sm-4">Certificate no.</dt><dd className="col-sm-8">{c.certificateId}</dd>
            <dt className="col-sm-4">Code</dt><dd className="col-sm-8"><code>{c.code}</code></dd>
          </dl>
          <p className="small mb-0 mt-3">Make sure these details match the paper certificate you were shown.</p>
        </div>
      )}
    </PublicShell>
  );
}
