
import { Routes, Route } from 'react-router-dom'

import Home from '../pages/Home'
import Login from '../pages/auth/Login'
import Register from '../pages/auth/Register'

import CustomerHome from '../pages/customer/CustomerHome'
import AdminHome from '../pages/admin/AdminHome'

import Unauthorized from '../pages/Unauthorized'
import NotFound from '../pages/NotFound'

import ProtectedRoute from './ProtectedRoute'

function AppRoutes() {
  return (
    <Routes>

      {/* Public routes */}

      <Route
        path="/"
        element={<Home />}
      />

      <Route
        path="/login"
        element={<Login />}
      />

      <Route
        path="/register"
        element={<Register />}
      />

      {/* Customer protected route */}

      <Route
        path="/customer"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <CustomerHome />
          </ProtectedRoute>
        }
      />

      {/* Admin protected route */}

      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminHome />
          </ProtectedRoute>
        }
      />

      {/* Unauthorized access */}

      <Route
        path="/unauthorized"
        element={<Unauthorized />}
      />

      {/* Page not found */}

      <Route
        path="*"
        element={<NotFound />}
      />

    </Routes>
  )
}

export default AppRoutes
