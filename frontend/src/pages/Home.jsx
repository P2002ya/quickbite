
import { Link } from 'react-router-dom'

function Home() {
  return (
    <main className="qb-page d-flex align-items-center">
      <div className="container py-5 text-center">

        <h1 className="display-3 fw-bold mb-3">
          Quick<span className="qb-brand-accent">Bite</span>
        </h1>

        <h2 className="h3 mb-3">
          Delicious food, delivered to your doorstep.
        </h2>

        <p className="qb-text-muted mb-4">
          Discover restaurants, explore your favourite
          meals and enjoy convenient food delivery.
        </p>

        <div className="d-flex flex-wrap justify-content-center gap-3">

          <Link to="/login" className="qb-btn qb-btn-primary">
            Login
          </Link>

          <Link to="/register" className="qb-btn qb-btn-outline">
            Create Account
          </Link>

        </div>
      </div>
    </main>
  )
}

export default Home
