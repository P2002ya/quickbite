import { Link } from 'react-router-dom'
import useAuth from '../../hooks/useAuth'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

function CustomerHome() {
  const { user } = useAuth()
  const { cart, cartCount } = useCart()
  const { location, hasLocation, hasIncompleteDefaultAddress, openSelector } =
    useDeliveryLocation()

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="qb-card mb-4">
          <p className="qb-text-primary fw-bold mb-1">CUSTOMER DASHBOARD</p>
          <h1 className="display-6 fw-bold mb-2">
            Welcome back, {user?.fullName || 'QuickBite Customer'}
          </h1>
          <p className="qb-text-muted mb-4">
            Browse local partner restaurants, discover meals by budget and PIN code, and manage
            your shopping cart with live Cart Guardian protection.
          </p>

          <div className="d-flex flex-wrap gap-3">
            <Link to="/restaurants" className="qb-btn qb-btn-primary text-decoration-none">
              Browse Restaurants
            </Link>
            <Link to="/meals" className="qb-btn qb-btn-outline text-decoration-none">
              Smart Meal Finder
            </Link>
            <Link to="/cart" className="qb-btn qb-btn-outline text-decoration-none">
              Shopping Cart {cartCount > 0 ? `(${cartCount})` : ''}
            </Link>
          </div>
        </div>

        <div className="row g-4">
          <div className="col-12 col-md-6">
            <div className="qb-card h-100">
              <h2 className="h5 mb-2">Active Shopping Cart</h2>
              {cart?.empty || cartCount === 0 ? (
                <p className="qb-text-muted mb-0">
                  Your cart is currently empty. Add items from any open restaurant menu to get
                  started.
                </p>
              ) : (
                <p className="mb-0">
                  Ordering <strong>{cartCount}</strong> item(s) from{' '}
                  <strong>{cart.restaurantName}</strong> · Current Total:{' '}
                  <strong className="qb-text-primary">
                    ₹{Number(cart.totalAmount || 0).toFixed(2)}
                  </strong>
                </p>
              )}
            </div>
          </div>

          <div className="col-12 col-md-6">
            <div className="qb-card h-100 d-flex flex-column justify-content-between">
              <div>
                <h2 className="h5 mb-2">Delivery &amp; Account Summary</h2>
                <p className="qb-text-muted mb-2">
                  <strong>Saved Phone:</strong> {user?.phone || 'Not added yet'}
                </p>
                <p className="qb-text-muted mb-2">
                  <strong>Delivery Address:</strong> {user?.address || 'Add an address at checkout'}
                </p>
                <p className="qb-text-muted mb-2">
                  <strong>Active Delivery Location:</strong>{' '}
                  {hasLocation
                    ? `PIN ${location.pinCode}${location.city ? ` (${location.city})` : ''}`
                    : 'Not selected'}
                  {hasIncompleteDefaultAddress && (
                    <span className="badge text-bg-warning ms-2">Legacy PIN Needed</span>
                  )}
                </p>
                <p className="qb-text-muted mb-3">
                  <strong>Profile PIN Code:</strong> {user?.pinCode || 'Not set'}
                </p>
              </div>
              <div className="d-flex flex-wrap gap-2">
                <button
                  type="button"
                  className="btn btn-warning btn-sm fw-semibold"
                  onClick={openSelector}
                >
                  {hasLocation ? 'Change Location' : 'Set Delivery PIN'}
                </button>
                <Link to="/profile" className="btn qb-btn-outline btn-sm">
                  Manage Profile &amp; Addresses
                </Link>
                <Link to="/meals" className="btn qb-btn-outline btn-sm">
                  Smart Meal Finder
                </Link>
                <Link to="/cart" className="btn qb-btn-primary btn-sm">
                  View Cart
                </Link>
              </div>
            </div>
          </div>
        </div>
      </div>
    </main>
  )
}

export default CustomerHome
