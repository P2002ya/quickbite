
import { Link } from 'react-router-dom'

function Unauthorized() {
  return (
    <main className="qb-page d-flex align-items-center">
      <div className="container text-center py-5">

        <h1 className="display-1 text-danger fw-bold">
          403
        </h1>

        <h2>Access Denied</h2>

        <p className="qb-text-muted mb-4">
          You do not have permission to access this page.
        </p>

        <Link to="/" className="qb-btn qb-btn-primary">
          Back to Home
        </Link>

      </div>
    </main>
  )
}

export default Unauthorized
