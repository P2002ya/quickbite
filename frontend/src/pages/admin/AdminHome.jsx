import { Link } from 'react-router-dom'

function AdminHome() {
  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="qb-card">

          <p className="qb-text-primary fw-bold mb-2">
            QUICKBITE ADMIN
          </p>

          <h1>Admin Dashboard</h1>

          <p className="qb-text-muted">
            Manage your QuickBite food delivery application.
          </p>

          <p>
            Manage restaurant information and availability.
            Food, customer and order management will be
            added in upcoming phases.
          </p>

          <div className="d-flex flex-wrap gap-3 mt-4">

            <Link
              to="/admin/restaurants"
              className="qb-btn qb-btn-primary"
            >
              Manage Restaurants
            </Link>

            <Link
              to="/admin/categories"
              className="qb-btn qb-btn-outline"
            >
              Manage Categories
            </Link>

            <Link
              to="/admin/users"
              className="qb-btn qb-btn-outline"
            >
              Manage Users
            </Link>

            <Link
              to="/restaurants"
              className="qb-btn qb-btn-outline"
            >
              Explore Restaurants
            </Link>

          </div>

        </div>
      </div>
    </main>
  )
}

export default AdminHome
