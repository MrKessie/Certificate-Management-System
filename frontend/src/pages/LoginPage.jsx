import { useState } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { homeFor, useAuth } from '../auth';
import { SubmitButton } from '../components/ui';
import PublicShell from '../components/PublicShell';

export default function LoginPage() {
  const { user, login, verifyTwoFactor } = useAuth();
  const location = useLocation();
  const [userId, setUserId] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [code, setCode] = useState('');
  const [step, setStep] = useState('password'); // 'password' | 'code'
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // Once signed in, go back to the page the visitor asked for (the router sends a user who may not see
  // that page to their own dashboard), otherwise to the dashboard. This runs as soon as the auth context
  // learns about the user, which is why submit() does not navigate itself.
  if (user) {
    if (user.mustChangePassword) return <Navigate to="/change-password" replace />;
    const from = location.state?.from;
    return <Navigate to={from && from !== '/login' ? from : homeFor(user)} replace />;
  }

  const submitPassword = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const result = await login(userId.trim(), password);
      if (result.twoFactor) {
        setStep('code');
        setPassword('');
        setBusy(false);
      }
    } catch (err) {
      setError(err.status === 401 || err.status === 403
        ? (err.data?.message || 'Invalid user ID or password.')
        : err.message || 'Could not sign in. Please try again.');
      setBusy(false);
    }
  };

  const submitCode = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await verifyTwoFactor(code.replace(/\s/g, ''));
    } catch (err) {
      setError(err.message || 'That code is not right.');
      if (err.status === 401) { setStep('password'); setCode(''); }
      setBusy(false);
    }
  };

  const footer = (
    <Link to="/verify" className="text-white-50 small"><i className="bi bi-patch-check me-1" />Check a certificate</Link>
  );

  if (step === 'code') {
    return (
      <PublicShell title="Two-factor sign-in" subtitle="Enter the 6-digit code from your authenticator app" footer={footer}>
        {error && <div className="alert alert-danger py-2" role="alert">{error}</div>}
        <form onSubmit={submitCode}>
          <div className="mb-4">
            <label htmlFor="code" className="form-label">Code</label>
            <input id="code" className="form-control form-control-lg text-center code-input" inputMode="numeric"
                   autoComplete="one-time-code" pattern="\d{3}\s?\d{3}" maxLength={7} value={code}
                   onChange={(e) => setCode(e.target.value)} required autoFocus />
          </div>
          <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100">Verify</SubmitButton>
          <button type="button" className="btn btn-link w-100 mt-2" onClick={() => { setStep('password'); setCode(''); setError(''); }}>
            Use a different account
          </button>
        </form>
      </PublicShell>
    );
  }

  return (
    <PublicShell title="Certificate Management System" subtitle="Sign in to continue" footer={footer}>
      {error && <div className="alert alert-danger py-2" role="alert">{error}</div>}
      <form onSubmit={submitPassword}>
        <div className="mb-3">
          <label htmlFor="userId" className="form-label">User ID</label>
          <input id="userId" className="form-control form-control-lg" inputMode="numeric" autoComplete="username"
                 value={userId} onChange={(e) => setUserId(e.target.value)} required autoFocus />
        </div>
        <div className="mb-2">
          <label htmlFor="password" className="form-label">Password</label>
          <div className="input-group input-group-lg">
            <input id="password" type={showPassword ? 'text' : 'password'} className="form-control"
                   autoComplete="current-password" value={password}
                   onChange={(e) => setPassword(e.target.value)} required />
            <button type="button" className="btn btn-outline-secondary" onClick={() => setShowPassword((s) => !s)}
                    aria-label={showPassword ? 'Hide password' : 'Show password'}>
              <i className={`bi ${showPassword ? 'bi-eye-slash' : 'bi-eye'}`} />
            </button>
          </div>
        </div>
        <div className="text-end mb-4"><Link to="/forgot-password" className="small">Forgot your password?</Link></div>
        <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100">Sign in</SubmitButton>
      </form>
    </PublicShell>
  );
}
