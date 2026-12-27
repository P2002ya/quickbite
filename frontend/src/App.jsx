import { useLocation } from 'react-router-dom'
import Navbar from './components/layout/Navbar'
import Footer from './components/layout/Footer'
import ToastBanner from './components/common/ToastBanner'
import CartConflictModal from './components/cart/CartConflictModal'
import FloatingCartBar, { shouldShowFloatingCart } from './components/cart/FloatingCartBar'
import LocationSelectorModal from './components/location/LocationSelectorModal'
import AppRoutes from './routes/AppRoutes'
import useAuth from './hooks/useAuth'
import useCart from './hooks/useCart'

function App() {
  const { pathname } = useLocation()
  const { isAuthenticated, isCustomer } = useAuth()
  const { cartCount } = useCart()
  const hasFloatingCart = shouldShowFloatingCart(pathname, isAuthenticated, isCustomer, cartCount)

  return (
    <div className="qb-app">

      <Navbar />
      <ToastBanner />

      <div className={`qb-app-content ${hasFloatingCart ? 'qb-app-content--with-cart' : ''}`}>
        <AppRoutes />
      </div>

      <FloatingCartBar />
      <LocationSelectorModal />
      <CartConflictModal />
      <Footer />

    </div>
  )
}

export default App
