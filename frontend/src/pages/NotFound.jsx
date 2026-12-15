
import { Link } from 'react-router-dom'

function NotFound() {
  return (
    <main className="qb-page d-flex align-items-center">
      <div className="container text-center py-5">

        <h1 className="display-1 qb-text-primary fw-bold">
          404
        </h1>

        <h2>Page Not Found</h2>

        <p className="qb-text-muted mb-4">
          The page you are looking for does not exist.
        </p>

        <Link to="/" className="qb-btn qb-btn-primary">
          Back to Home
        </Link>

      </div>
    </main>
  )
}

export default NotFound
