
import { Routes, Route } from 'react-router-dom'

import Home from '../pages/Home'
import Login from '../pages/auth/Login'
import Register from '../pages/auth/Register'
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage'
import ResetPasswordPage from '../pages/auth/ResetPasswordPage'

import CustomerHome from '../pages/customer/CustomerHome'
import ProfilePage from '../pages/customer/ProfilePage'
import CartPage from '../pages/cart/CartPage'
import CheckoutPage from '../pages/checkout/CheckoutPage'
import OrderConfirmationPage from '../pages/orders/OrderConfirmationPage'
import OrderHistoryPage from '../pages/orders/OrderHistoryPage'
import OrderReceiptPage from '../pages/orders/OrderReceiptPage'
import AdminHome from '../pages/admin/AdminHome'
import OwnerDashboardPage from '../pages/owner/OwnerDashboardPage'

// Phase 6 - Public restaurant pages & Phase 7 Smart Meal Finder
import RestaurantListPage from '../pages/restaurant/RestaurantListPage'
import RestaurantDetailsPage from '../pages/restaurant/RestaurantDetailsPage'
import SmartMealFinderPage from '../pages/food/SmartMealFinderPage'

// Phase 6 / FC / Phase 7 - ADMIN management
import AdminRestaurantPage from '../pages/admin/AdminRestaurantPage'
import CreateRestaurantPage from '../pages/admin/CreateRestaurantPage'
import EditRestaurantPage from '../pages/admin/EditRestaurantPage'
import AdminRestaurantMenuPage from '../pages/admin/AdminRestaurantMenuPage'
import AdminCategoryPage from '../pages/admin/AdminCategoryPage'
import AdminUsersPage from '../pages/admin/AdminUsersPage'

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

      <Route
        path="/register-owner"
        element={<Register defaultAccountType="RESTAURANT_OWNER" />}
      />

      <Route
        path="/forgot-password"
        element={<ForgotPasswordPage />}
      />

      <Route
        path="/reset-password"
        element={<ResetPasswordPage />}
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

      <Route
        path="/meals"
        element={<SmartMealFinderPage />}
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

      <Route
        path="/profile"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <ProfilePage />
          </ProtectedRoute>
        }
      />

      <Route
        path="/cart"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <CartPage />
          </ProtectedRoute>
        }
      />

      <Route
        path="/checkout"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <CheckoutPage />
          </ProtectedRoute>
        }
      />

      <Route
        path="/orders"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <OrderHistoryPage />
          </ProtectedRoute>
        }
      />

      <Route
        path="/orders/:orderId/confirmation"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <OrderConfirmationPage />
          </ProtectedRoute>
        }
      />

      <Route
        path="/orders/:orderId"
        element={
          <ProtectedRoute allowedRoles={['CUSTOMER']}>
            <OrderReceiptPage />
          </ProtectedRoute>
        }
      />

      {/* Restaurant Owner protected route */}

      <Route
        path="/owner"
        element={
          <ProtectedRoute allowedRoles={['RESTAURANT_OWNER']}>
            <OwnerDashboardPage />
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

      {/* ADMIN user management */}

      <Route
        path="/admin/users"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminUsersPage />
          </ProtectedRoute>
        }
      />

      {/* ADMIN category management */}

      <Route
        path="/admin/categories"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminCategoryPage />
          </ProtectedRoute>
        }
      />

      {/* ADMIN restaurant menu & service area management */}

      <Route
        path="/admin/restaurants/:id/menu"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminRestaurantMenuPage />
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
