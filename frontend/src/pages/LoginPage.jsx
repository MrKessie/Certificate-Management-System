import { useState } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { homeFor, useAuth } from '../auth';
import { SubmitButton } from '../components/ui';

const logo = `${import.meta.env.BASE_URL}uew-logo.png`;

export default function LoginPage() {
  const { user, login } = useAuth();
  const location = useLocation();
  const [userId, setUserId] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  // Once signed in, go back to the page the visitor asked for (the router sends a user who may not see
  // that page to their own dashboard), otherwise to the dashboard. This runs as soon as the auth context
  // learns about the user, which is why submit() does not navigate itself.
  if (user) {
    const from = location.state?.from;
    return <Navigate to={from && from !== '/login' ? from : homeFor(user)} replace />;
  }

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await login(userId.trim(), password);
    } catch (err) {
      setError(err.status === 401 || err.status === 403
        ? 'Invalid user ID or password.'
        : err.message || 'Could not sign in. Please try again.');
      setBusy(false);
    }
  };

  return (
    <div className="login-page">
      <div className="card login-card">
        <div className="card-body">
          <div className="login-logo"><img src={logo} alt="University of Education, Winneba" /></div>
          <h1 className="h4 text-center mb-1">Certificate Management System</h1>
          <p className="text-center text-muted mb-4">Sign in to continue</p>

          {error && <div className="alert alert-danger py-2" role="alert">{error}</div>}

          <form onSubmit={submit} noValidate={false}>
            <div className="mb-3">
              <label htmlFor="userId" className="form-label">User ID</label>
              <input id="userId" className="form-control form-control-lg" inputMode="numeric" autoComplete="username"
                     value={userId} onChange={(e) => setUserId(e.target.value)} required autoFocus />
            </div>
            <div className="mb-4">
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
            <SubmitButton busy={busy} className="btn btn-primary btn-lg w-100">Sign in</SubmitButton>
          </form>
        </div>
      </div>
    </div>
  );
}
