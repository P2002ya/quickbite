
import { Link } from 'react-router-dom'

function CustomerHome() {
  return (
    <main className="qb-page qb-section">
      <div className="container">

        <div className="qb-card">

          <h1>Customer Dashboard</h1>

          <p className="qb-text-muted">
            Welcome to QuickBite.
          </p>

          <p>
            Restaurants, food items, shopping cart and
            order management will be implemented in
            upcoming phases.
          </p>

          <Link to="/" className="qb-btn qb-btn-outline">
            Back to Home
          </Link>

        </div>
      </div>
    </main>
  )
}

export default CustomerHome
