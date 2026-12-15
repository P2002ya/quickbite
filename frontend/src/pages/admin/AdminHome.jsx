
import { Link } from 'react-router-dom'

function AdminHome() {
  return (
    <main className="qb-page qb-section">
      <div className="container">

        <div className="qb-card">

          <h1>Admin Dashboard</h1>

          <p className="qb-text-muted">
            QuickBite Administration
          </p>

          <p>
            Restaurant management, food management,
            customer management and order management
            will be implemented in upcoming phases.
          </p>

          <Link to="/" className="qb-btn qb-btn-outline">
            Back to Home
          </Link>

        </div>
      </div>
    </main>
  )
}

export default AdminHome
