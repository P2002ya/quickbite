
import { useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { ChevronDown, MapPin } from 'lucide-react'

import useAuth from '../../hooks/useAuth'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'
import { clearCsrfToken } from '../../api/csrfService'
import Button from '../common/Button'
import AlertMessage from '../common/AlertMessage'

function Navbar() {
  const navigate = useNavigate()

  const {
    user,
    loading,
    sessionError,
    isAuthenticated,
    isCustomer,
    isOwner,
    isAdmin,
    logout,
  } = useAuth()

  const { cartCount } = useCart()
  const { location, hasLocation, openSelector } = useDeliveryLocation()

  const [menuOpen, setMenuOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)
  const [logoutError, setLogoutError] = useState('')

  function closeMenu() {
    setMenuOpen(false)
  }

  function getNavLinkClass({ isActive }) {
    return `nav-link ${
      isActive ? 'qb-text-primary fw-semibold' : ''
    }`
  }

  // Handle secure session-based logout
  
async function handleLogout() {
  if (loggingOut) return

  setLoggingOut(true)
  setLogoutError('')

  try {
    await logout()

    closeMenu()

    navigate('/login', {
      replace: true,
    })
  } catch (error) {
    if (error.response?.status === 403) {
      clearCsrfToken()

      setLogoutError(
        'Security token expired or access was denied. Please try again.'
      )
    } else if (!error.response) {
      setLogoutError(
        'Unable to confirm logout. Check your connection and refresh the page to verify your session.'
      )
    } else {
      setLogoutError(
        'Unable to log out. Please try again.'
      )
    }
  } finally {
    setLoggingOut(false)
  }
}

  // Redirect brand link according to user role
  const brandDestination = isAdmin
    ? '/admin'
    : isOwner
      ? '/owner'
      : isCustomer
        ? '/customer'
        : '/'

  const showLocationButton = !isOwner && !isAdmin

  return (
    <header className="bg-white border-bottom shadow-sm">
      <nav
        className="navbar navbar-expand-lg"
        aria-label="Main navigation"
      >
        <div className="container py-2 gap-2">

          {/* QuickBite brand */}
          <Link
            to={brandDestination}
            className="navbar-brand qb-brand text-decoration-none me-2"
            onClick={closeMenu}
          >
            Quick<span className="qb-brand-accent">Bite</span>
          </Link>

          {/* Global delivery location trigger for guests and customers */}
          {showLocationButton && (
            <button
              type="button"
              className="btn btn-sm btn-outline-warning text-dark d-inline-flex align-items-center gap-1 rounded-pill px-3 py-1 me-auto"
              onClick={() => {
                closeMenu()
                openSelector()
              }}
              aria-label={
                hasLocation
                  ? `Delivery location PIN ${location.pinCode}. Change location`
                  : 'Set delivery PIN location'
              }
            >
              <MapPin size={15} className="qb-text-primary flex-shrink-0" aria-hidden="true" />
              <span className="small fw-semibold text-truncate" style={{ maxWidth: '175px' }}>
                {hasLocation
                  ? `${location.city ? `${location.city} · ` : 'PIN '}${location.pinCode}`
                  : 'Set Delivery PIN'}
              </span>
              <ChevronDown size={14} className="text-muted flex-shrink-0" aria-hidden="true" />
            </button>
          )}

          {/* Mobile navigation toggle */}
          <button
            type="button"
            className="navbar-toggler"
            aria-controls="quickbiteNavigation"
            aria-expanded={menuOpen}
            aria-label="Toggle navigation"
            onClick={() => setMenuOpen(!menuOpen)}
          >
            <span className="navbar-toggler-icon" />
          </button>

          <div
            id="quickbiteNavigation"
            className={`collapse navbar-collapse ${
              menuOpen ? 'show' : ''
            }`}
          >
            <ul className="navbar-nav ms-auto align-items-lg-center gap-lg-3">

              {/* Session loading */}
              {loading && (
                <li className="nav-item">
                  <span
                    className="qb-text-muted small"
                    role="status"
                  >
                    Checking session...
                  </span>
                </li>
              )}

              {/* Session verification failure */}
              {!loading && sessionError && (
                <li className="nav-item">
                  <span className="text-danger small">
                    Session unavailable
                  </span>
                </li>
              )}

              {/* Guest navigation */}
              {!loading &&
                !sessionError &&
                !isAuthenticated && (
                  <>
                    <li className="nav-item">
                      <NavLink
                        to="/"
                        end
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Home
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/restaurants"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Restaurants
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/meals"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Smart Meal Finder
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/login"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Login
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <Link
                        to="/register"
                        className="qb-btn qb-btn-primary text-decoration-none"
                        onClick={closeMenu}
                      >
                        Register
                      </Link>
                    </li>
                  </>
                )}

              {/* Customer navigation */}
              {!loading &&
                !sessionError &&
                isCustomer && (
                  <>
                    <li className="nav-item">
                      <NavLink
                        to="/"
                        end
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Home
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/restaurants"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Restaurants
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/meals"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Smart Meal Finder
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/cart"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Cart
                        {cartCount > 0 && (
                          <span className="badge rounded-pill text-bg-warning ms-1">
                            {cartCount}
                          </span>
                        )}
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/orders"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Orders
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/customer"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Dashboard
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/profile"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Profile
                      </NavLink>
                    </li>
                  </>
                )}

              {/* Restaurant Owner navigation */}
              {!loading &&
                !sessionError &&
                isOwner && (
                  <>
                    <li className="nav-item">
                      <NavLink
                        to="/owner"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Owner Dashboard
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/restaurants"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Browse Marketplace
                      </NavLink>
                    </li>
                  </>
                )}

              {/* Admin navigation */}
              {!loading &&
                !sessionError &&
                isAdmin && (
                  <>
                    <li className="nav-item">
                      <NavLink
                        to="/admin"
                        end
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Admin Dashboard
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/admin/restaurants"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Restaurants
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/admin/categories"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Categories
                      </NavLink>
                    </li>

                    <li className="nav-item">
                      <NavLink
                        to="/admin/users"
                        className={getNavLinkClass}
                        onClick={closeMenu}
                      >
                        Users
                      </NavLink>
                    </li>
                  </>
                )}

              {/* Authenticated user information */}
              {!loading &&
                !sessionError &&
                isAuthenticated && (
                  <>
                    <li className="nav-item">
                      <span className="small qb-text-muted">
                        Welcome,{' '}
                        <strong className="text-dark">
                          {user?.fullName}
                        </strong>
                      </span>
                    </li>

                    {/* Logout button */}
                    <li className="nav-item">
                      <Button
                        variant="outline"
                        loading={loggingOut}
                        onClick={handleLogout}
                      >
                        {loggingOut
                          ? 'Logging out...'
                          : 'Logout'}
                      </Button>
                    </li>
                  </>
                )}

            </ul>
          </div>
        </div>
      </nav>

      {/* Logout error message */}
      {logoutError && (
        <div className="container pb-2">
          <AlertMessage
            type="error"
            message={logoutError}
            onClose={() => setLogoutError('')}
          />
        </div>
      )}
    </header>
  )
}

export default Navbar
