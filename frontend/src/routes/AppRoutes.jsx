
import { Routes, Route } from 'react-router-dom'

import Home from '../pages/Home'
import Login from '../pages/auth/Login'
import Register from '../pages/auth/Register'

import CustomerHome from '../pages/customer/CustomerHome'
import AdminHome from '../pages/admin/AdminHome'

// Phase 6 - Public restaurant pages
import RestaurantListPage from '../pages/restaurant/RestaurantListPage'
import RestaurantDetailsPage from '../pages/restaurant/RestaurantDetailsPage'

// Phase 6 - ADMIN restaurant management
import AdminRestaurantPage from '../pages/admin/AdminRestaurantPage'
import CreateRestaurantPage from '../pages/admin/CreateRestaurantPage'
import EditRestaurantPage from '../pages/admin/EditRestaurantPage'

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

      {/* Public restaurant listing */}

      <Route
        path="/restaurants"
        element={<RestaurantListPage />}
      />

      {/* Public restaurant details */}

      <Route
        path="/restaurants/:id"
        element={<RestaurantDetailsPage />}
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

      {/* ADMIN dashboard */}

      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminHome />
          </ProtectedRoute>
        }
      />

      {/* ADMIN restaurant management */}

      <Route
        path="/admin/restaurants"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminRestaurantPage />
          </ProtectedRoute>
        }
      />

      {/* ADMIN create restaurant */}

      <Route
        path="/admin/restaurants/new"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <CreateRestaurantPage />
          </ProtectedRoute>
        }
      />

      {/* ADMIN edit restaurant */}

      <Route
        path="/admin/restaurants/:id/edit"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <EditRestaurantPage />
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
