import { Link, useLocation } from 'react-router-dom'
import { ShoppingBag, ArrowRight } from 'lucide-react'
import useAuth from '../../hooks/useAuth'
import useCart from '../../hooks/useCart'

export function shouldShowFloatingCart(pathname, isAuthenticated, isCustomer, cartCount) {
  if (!isAuthenticated || !isCustomer || cartCount <= 0) {
    return false
  }
  if (pathname === '/cart' || pathname === '/checkout') {
    return false
  }
  if (pathname === '/orders' || pathname.startsWith('/orders/')) {
    return false
  }
  if (pathname === '/profile') {
    return false
  }
  return true
}

function FloatingCartBar() {
  const { pathname } = useLocation()
  const { isAuthenticated, isCustomer } = useAuth()
  const { cart, cartCount } = useCart()

  if (!shouldShowFloatingCart(pathname, isAuthenticated, isCustomer, cartCount)) {
    return null
  }

  return (
    <div className="qb-floating-cart" role="region" aria-label="Active shopping cart summary">
      <div className="container">
        <div className="qb-floating-cart__inner">
          <div className="d-flex align-items-center gap-3 min-width-0">
            <span className="qb-floating-cart__icon" aria-hidden="true">
              <ShoppingBag size={20} />
            </span>
            <div className="min-width-0">
              <div className="fw-bold text-white text-truncate">
                {cartCount} item{cartCount > 1 ? 's' : ''} · ₹{Number(cart?.totalAmount || 0).toFixed(2)}
              </div>
              <div className="small text-white-50 text-truncate">
                From {cart?.restaurantName || 'QuickBite Partner'}
              </div>
            </div>
          </div>

          <Link
            to="/cart"
            className="btn btn-light btn-sm fw-bold d-inline-flex align-items-center gap-2 px-3 py-2 rounded-3 flex-shrink-0"
          >
            <span>View Cart</span>
            <ArrowRight size={16} aria-hidden="true" />
          </Link>
        </div>
      </div>
    </div>
  )
}

export default FloatingCartBar
