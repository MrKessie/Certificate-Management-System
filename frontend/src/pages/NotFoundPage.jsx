import { Link } from 'react-router-dom';
import { homeFor, useAuth } from '../auth';

export default function NotFoundPage() {
  const { user } = useAuth();
  return (
    <div className="text-center py-5">
      <div className="display-4 fw-semibold text-primary">404</div>
      <p className="lead">That page does not exist.</p>
      <Link className="btn btn-primary" to={homeFor(user)}>Back to the dashboard</Link>
    </div>
  );
}
