
import Navbar from './components/layout/Navbar'
import Footer from './components/layout/Footer'
import AppRoutes from './routes/AppRoutes'

function App() {
  return (
    <div className="qb-app">

      <Navbar />

      <div className="qb-app-content">
        <AppRoutes />
      </div>

      <Footer />

    </div>
  )
}

export default App