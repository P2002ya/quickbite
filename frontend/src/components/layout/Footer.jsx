import { Link } from 'react-router-dom'

function Footer() {
  const currentYear = new Date().getFullYear()

  return (
    <footer className="bg-dark text-light mt-auto qb-no-print">
      <div className="container py-4">
        <div className="row gy-4 align-items-start">
          <div className="col-12 col-md-5">
            <h2 className="qb-brand text-white mb-2">
              Quick<span style={{ color: 'var(--qb-primary)' }}>Bite</span>
            </h2>
            <p className="text-white-50 small mb-0">
              Discover smarter. Spend better. Order confidently from verified local restaurants.
            </p>
          </div>

          <div className="col-6 col-md-3">
            <h6 className="fw-semibold mb-2 text-white">Explore</h6>
            <ul className="list-unstyled small mb-0 d-flex flex-column gap-1">
              <li>
                <Link to="/restaurants" className="text-white-50 text-decoration-none">
                  Restaurants
                </Link>
              </li>
              <li>
                <Link to="/meals" className="text-white-50 text-decoration-none">
                  Smart Meal Finder
                </Link>
              </li>
              <li>
                <Link to="/cart" className="text-white-50 text-decoration-none">
                  Shopping Cart
                </Link>
              </li>
            </ul>
          </div>

          <div className="col-6 col-md-4">
            <h6 className="fw-semibold mb-2 text-white">Partner &amp; Accounts</h6>
            <ul className="list-unstyled small mb-0 d-flex flex-column gap-1">
              <li>
                <Link to="/register" className="text-white-50 text-decoration-none">
                  Customer Sign Up
                </Link>
              </li>
              <li>
                <Link to="/register-owner" className="text-white-50 text-decoration-none">
                  Partner Your Restaurant
                </Link>
              </li>
              <li>
                <Link to="/login" className="text-white-50 text-decoration-none">
                  Account Login
                </Link>
              </li>
            </ul>
          </div>
        </div>

        <hr className="border-secondary my-3" />

        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 text-white-50 small">
          <span>&copy; {currentYear} QuickBite Marketplace. All rights reserved.</span>
          <span>Cash on Delivery &amp; Transparent Billing</span>
        </div>
      </div>
    </footer>
  )
}

export default Footer
