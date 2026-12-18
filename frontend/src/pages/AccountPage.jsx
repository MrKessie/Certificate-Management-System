import { useEffect, useState } from 'react';
import { postForm } from '../api/client';
import { api } from '../api/endpoints';
import { useAuth } from '../auth';
import { alertError, alertSuccess, useFetch } from '../utils';
import { Card, PageHeader, SubmitButton } from '../components/ui';
import { PasswordInput, passwordProblem, passwordRules } from './PasswordPages';

function ChangePasswordCard() {
  const [current, setCurrent] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    const problem = passwordProblem(password, confirmation);
    if (problem) { alertError('Password not changed', problem); return; }
    setBusy(true);
    try {
      const result = await postForm(api.account.changePassword, { currentPassword: current, newPassword: password });
      setCurrent(''); setPassword(''); setConfirmation('');
      alertSuccess('Password changed', result.message);
    } catch (err) {
      alertError('Password not changed', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Card title="Password">
      <form onSubmit={submit}>
        <PasswordInput id="acc-current" label="Current password" value={current} onChange={setCurrent} autoComplete="current-password" />
        <PasswordInput id="acc-new" label="New password" value={password} onChange={setPassword} hint={passwordRules} />
        <PasswordInput id="acc-confirm" label="Repeat the new password" value={confirmation} onChange={setConfirmation} />
        <SubmitButton busy={busy}>Change password</SubmitButton>
      </form>
    </Card>
  );
}

function EmailCard({ me, onSaved }) {
  const [email, setEmail] = useState('');
  const [busy, setBusy] = useState(false);
  useEffect(() => { setEmail(me.email || ''); }, [me.email]);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(api.account.email, { email: email.trim() });
      onSaved();
      alertSuccess('Saved', result.message);
    } catch (err) {
      alertError('Email not saved', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Card title="Email address">
      <form onSubmit={submit}>
        <div className="mb-3">
          <label htmlFor="acc-email" className="form-label">Email</label>
          <input id="acc-email" type="email" className="form-control" value={email} maxLength={120}
                 onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
          <div className="form-text">
            Used only to send you a link if you forget your password.
            {!me.emailEnabled && ' (Email is not set up on this server yet, so reset links cannot be sent.)'}
          </div>
        </div>
        <SubmitButton busy={busy}>Save email</SubmitButton>
      </form>
    </Card>
  );
}

function TwoFactorCard({ me, onChanged }) {
  const [setup, setSetup] = useState(null); // { secret, qr }
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);

  const start = async () => {
    setBusy(true);
    try {
      setSetup(await postForm(api.account.twoFactorSetup, {}));
      setCode('');
    } catch (err) {
      alertError('Could not start', err.message);
    } finally {
      setBusy(false);
    }
  };

  const enable = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(api.account.twoFactorEnable, { code: code.replace(/\s/g, '') });
      setSetup(null);
      onChanged();
      alertSuccess('Two-factor sign-in is on', `${result.message} From now on you will be asked for a code after your password.`);
    } catch (err) {
      alertError('Not turned on', err.message);
    } finally {
      setBusy(false);
    }
  };

  const disable = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await postForm(api.account.twoFactorDisable, { password });
      setPassword('');
      onChanged();
      alertSuccess('Two-factor sign-in is off', result.message);
    } catch (err) {
      alertError('Not turned off', err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Card title="Two-factor sign-in">
      {me.twoFactorEnabled ? (
        <>
          <p><span className="badge text-bg-success me-2"><i className="bi bi-shield-check me-1" />On</span>
            You are asked for a code from your authenticator app each time you sign in.</p>
          <form onSubmit={disable}>
            <PasswordInput id="acc-2fa-off" label="Password, to turn it off" value={password} onChange={setPassword}
                           autoComplete="current-password" />
            <SubmitButton busy={busy} className="btn btn-outline-danger">Turn off two-factor sign-in</SubmitButton>
          </form>
        </>
      ) : setup ? (
        <form onSubmit={enable}>
          <ol className="ps-3">
            <li className="mb-2">Open an authenticator app on your phone (Google Authenticator, Microsoft Authenticator or similar) and scan this code:</li>
          </ol>
          <div className="text-center mb-2"><img src={setup.qr} alt="QR code for the authenticator app" width={200} height={200} className="qr-image" /></div>
          <p className="small text-muted text-center">Cannot scan it? Enter this key instead: <code className="user-select-all">{setup.secret}</code></p>
          <ol className="ps-3" start={2}>
            <li className="mb-2">Type the 6-digit code the app shows:</li>
          </ol>
          <input id="acc-2fa-code" className="form-control form-control-lg text-center code-input mb-3" inputMode="numeric"
                 autoComplete="one-time-code" maxLength={7} value={code} onChange={(e) => setCode(e.target.value)} required
                 aria-label="Code from the authenticator app" />
          <div className="d-flex gap-2">
            <button type="button" className="btn btn-light" onClick={() => setSetup(null)}>Cancel</button>
            <SubmitButton busy={busy}>Turn on</SubmitButton>
          </div>
        </form>
      ) : (
        <>
          <p>Protect your administrator account with a code from your phone as well as your password.</p>
          <button type="button" className="btn btn-primary" onClick={start} disabled={busy}>
            <i className="bi bi-shield-lock me-2" />Set up two-factor sign-in
          </button>
        </>
      )}
    </Card>
  );
}

export default function AccountPage() {
  const { refresh } = useAuth();
  const { data: me, loading, error, reload } = useFetch(api.account.me, null);
  const changed = () => { reload(); refresh(); };

  return (
    <>
      <PageHeader title="My account" trail={['Account', me?.fullName || '']} />
      {error && <div className="alert alert-warning">Could not load your account: {error.message}</div>}
      {loading && !me && <span className="spinner-border text-primary" role="status" aria-label="Loading" />}
      {me && (
        <div className="row g-4">
          <div className="col-lg-6"><ChangePasswordCard /></div>
          <div className="col-lg-6 d-flex flex-column gap-4">
            <EmailCard me={me} onSaved={reload} />
            {me.twoFactorAllowed && <TwoFactorCard me={me} onChanged={changed} />}
          </div>
        </div>
      )}
    </>
  );
}
