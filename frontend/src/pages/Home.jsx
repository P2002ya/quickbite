import { Link } from 'react-router-dom'
import useAuth from '../hooks/useAuth'

function Home() {
  const { user, loading } = useAuth()

  const dashboardPath =
    user?.role === 'ADMIN'
      ? '/admin'
      : user?.role === 'RESTAURANT_OWNER'
        ? '/owner'
        : user?.role === 'CUSTOMER'
          ? '/customer'
          : null

  return (
    <main className="qb-page d-flex align-items-center">
      <div className="container py-5 text-center">

        <h1 className="display-3 fw-bold mb-3">
          Quick<span className="qb-brand-accent">Bite</span>
        </h1>

        <h2 className="h3 mb-3">
          Local flavours. Smarter choices.
        </h2>

        <p className="qb-text-muted mb-4">
          Discover restaurants, use the Smart Meal Finder by budget or PIN code, and enjoy local food delivery.
        </p>

        <div className="d-flex flex-wrap justify-content-center gap-3">

          <Link
            to="/restaurants"
            className="qb-btn qb-btn-primary"
          >
            Explore Restaurants
          </Link>

          <Link
            to="/meals"
            className="qb-btn qb-btn-outline"
          >
            Smart Meal Finder
          </Link>

          {!loading && dashboardPath && (
            <Link
              to={dashboardPath}
              className="qb-btn qb-btn-outline"
            >
              Go to Dashboard
            </Link>
          )}

          {!loading && !user && (
            <>
              <Link
                to="/login"
                className="qb-btn qb-btn-outline"
              >
                Login
              </Link>

              <Link
                to="/register"
                className="qb-btn qb-btn-outline"
              >
                Create Account
              </Link>

              <Link
                to="/register-owner"
                className="qb-btn qb-btn-outline"
              >
                Partner With Us
              </Link>
            </>
          )}

        </div>
      </div>
    </main>
  )
}

export default Home
