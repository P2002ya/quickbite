
import Navbar from './components/layout/Navbar'
import Footer from './components/layout/Footer'
import CartConflictModal from './components/cart/CartConflictModal'
import AppRoutes from './routes/AppRoutes'

function App() {
  return (
    <div className="qb-app">

      <Navbar />

      <div className="qb-app-content">
        <AppRoutes />
      </div>

      <CartConflictModal />
      <Footer />

    </div>
  )
}

export default App