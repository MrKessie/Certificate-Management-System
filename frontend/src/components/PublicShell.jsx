import { Link } from 'react-router-dom';

const logo = `${import.meta.env.BASE_URL}uew-logo.png`;

/** Centred card with the university logo, used by the sign-in page and the other public pages. */
export default function PublicShell({ title, subtitle, wide = false, children, footer }) {
  return (
    <div className="login-page">
      <div className={`card login-card ${wide ? 'login-card-wide' : ''}`}>
        <div className="card-body">
          <div className="login-logo"><img src={logo} alt="University of Education, Winneba" /></div>
          {title && <h1 className="h4 text-center mb-1">{title}</h1>}
          {subtitle && <p className="text-center text-muted mb-4">{subtitle}</p>}
          {children}
        </div>
      </div>
      {footer && <div className="public-footer">{footer}</div>}
    </div>
  );
}

export function BackToSignIn() {
  return <Link to="/login" className="small"><i className="bi bi-arrow-left me-1" />Back to sign in</Link>;
}
