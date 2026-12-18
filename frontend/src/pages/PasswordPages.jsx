import { useState } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { postForm } from '../api/client';
import { api } from '../api/endpoints';
import { homeFor, useAuth } from '../auth';
import { SubmitButton } from '../components/ui';
import PublicShell, { BackToSignIn } from '../components/PublicShell';

export const passwordRules = 'At least 8 characters, with at least one letter and one number.';

/** Checks the same rules as PasswordPolicy.java, so mistakes show before the form is sent. */
export function passwordProblem(password, confirmation) {
  if (password.length < 8) return 'The new password must be at least 8 characters long.';
  if (password.length > 72) return 'The new password must be at most 72 characters long.';
  if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) return 'The new password must contain at least one letter and one number.';
  if (confirmation !== undefined && password !== confirmation) return 'The two new passwords do not match.';
  return null;
}

export function PasswordInput({ id, label, value, onChange, autoComplete = 'new-password', hint, autoFocus }) {
  const [show, setShow] = useState(false);
  return (
    <div className="mb-3">
      <label htmlFor={id} className="form-label">{label}</label>
      <div className="input-group">
        <input id={id} type={show ? 'text' : 'password'} className="form-control" autoComplete={autoComplete}
               value={value} onChange={(e) => onChange(e.target.value)} required autoFocus={autoFocus} />
        <button type="button" className="btn btn-outline-secondary" onClick={() => setShow((s) => !s)}
                aria-label={show ? `Hide ${label.toLowerCase()}` : `Show ${label.toLowerCase()}`}>
          <i className={`bi ${show ? 'bi-eye-slash' : 'bi-eye'}`} />
        </button>
      </div>
      {hint && <div className="form-text">{hint}</div>}
    </div>
  );
}

export function ForgotPasswordPage() {
  const [value, setValue] = useState('');
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      setResult(await postForm(api.account.forgotPassword, { userIdOrEmail: value.trim() }));
    } catch (err) {
      setResult({ message: err.message, error: true });
    } finally {
      setBusy(false);
    }
  };

  return (
    <PublicShell title="Forgot your password?" subtitle="We will email you a link to choose a new one.">
      {result ? (
        <div className={`alert ${result.error || result.emailEnabled === false ? 'alert-warning' : 'alert-success'}`} role="status">
          {result.message}
        </div>
      ) : (
        <form onSubmit={submit}>
          <div className="mb-4">
            <label htmlFor="forgot-id" className="form-label">User ID or email address</label>
            <input id="forgot-id" className="form-control form-control-lg" value={value} autoComplete="username"
                   onChange={(e) => setValue(e.target.value)} required autoFocus />
          </div>
          <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100">Send reset link</SubmitButton>
        </form>
      )}
      <div className="text-center mt-3"><BackToSignIn /></div>
    </PublicShell>
  );
}

export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    const problem = passwordProblem(password, confirmation);
    if (problem) { setError(problem); return; }
    setBusy(true);
    setError('');
    try {
      const result = await postForm(api.account.resetPassword, { token, newPassword: password });
      setDone(result.message);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <PublicShell title="Choose a new password">
      {!token && <div className="alert alert-warning">This page needs the link from the reset email.</div>}
      {done ? (
        <>
          <div className="alert alert-success" role="status">{done}</div>
          <Link to="/login" className="btn btn-primary btn-lg w-100">Sign in</Link>
        </>
      ) : token && (
        <form onSubmit={submit}>
          {error && <div className="alert alert-danger py-2" role="alert">{error}</div>}
          <PasswordInput id="reset-new" label="New password" value={password} onChange={setPassword} hint={passwordRules} autoFocus />
          <PasswordInput id="reset-confirm" label="Repeat the new password" value={confirmation} onChange={setConfirmation} />
          <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100 mt-2">Save new password</SubmitButton>
        </form>
      )}
      <div className="text-center mt-3"><BackToSignIn /></div>
    </PublicShell>
  );
}

/** Shown after signing in with a temporary password; nothing else works until it is changed. */
export function ChangePasswordPage() {
  const { user, refresh, logout } = useAuth();
  const navigate = useNavigate();
  const [current, setCurrent] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  if (user === undefined) return null;
  if (user === null) return <Navigate to="/login" replace />;
  if (!user.mustChangePassword) return <Navigate to={homeFor(user)} replace />;

  const submit = async (e) => {
    e.preventDefault();
    const problem = passwordProblem(password, confirmation);
    if (problem) { setError(problem); return; }
    setBusy(true);
    setError('');
    try {
      await postForm(api.account.changePassword, { currentPassword: current, newPassword: password });
      await refresh();
      navigate(homeFor(user), { replace: true });
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  };

  return (
    <PublicShell title="Choose your own password"
                 subtitle={`Welcome, ${user.fullName}. Your password was set by an administrator: please replace it before you continue.`}>
      <form onSubmit={submit}>
        {error && <div className="alert alert-danger py-2" role="alert">{error}</div>}
        <PasswordInput id="change-current" label="Temporary password" value={current} onChange={setCurrent}
                       autoComplete="current-password" autoFocus />
        <PasswordInput id="change-new" label="New password" value={password} onChange={setPassword} hint={passwordRules} />
        <PasswordInput id="change-confirm" label="Repeat the new password" value={confirmation} onChange={setConfirmation} />
        <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100 mt-2">Save and continue</SubmitButton>
      </form>
      <div className="text-center mt-3">
        <button type="button" className="btn btn-link btn-sm" onClick={async () => { await logout(); navigate('/login'); }}>Sign out</button>
      </div>
    </PublicShell>
  );
}
