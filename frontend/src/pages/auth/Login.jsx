
import { useState, useEffect } from 'react'
import {
  Link,
  Navigate,
  useNavigate,
  useLocation,
} from 'react-router-dom'

import Button from '../../components/common/Button'
import InputField from '../../components/common/InputField'
import AlertMessage from '../../components/common/AlertMessage'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import useAuth from '../../hooks/useAuth'
import { validateLogin } from '../../utils/validation'
import { clearCsrfToken } from '../../api/csrfService'

const initialFormData = {
  email: '',
  password: '',
}

function getDashboardPath(role) {
  if (role === 'ADMIN') return '/admin'
  if (role === 'RESTAURANT_OWNER') return '/owner'
  if (role === 'CUSTOMER') return '/customer'
  return '/unauthorized'
}

function Login() {
  const navigate = useNavigate()
  const location = useLocation()

  const {
    login,
    user,
    loading,
    sessionError,
    restoreSession,
    logoutMessage,
    clearLogoutMessage,
  } = useAuth()

  const [formData, setFormData] =
    useState(initialFormData)

  const [errors, setErrors] = useState({})
  const [errorMessage, setErrorMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const [showPassword, setShowPassword] =
    useState(false)

  // Registration success notification
  const [successMessage, setSuccessMessage] =
    useState(location.state?.successMessage || '')

  // Synchronize navigation success notifications
  useEffect(() => {
    setSuccessMessage(
      location.state?.successMessage || ''
    )
  }, [location.key, location.state?.successMessage])

  // Prefer the logout notification from AuthContext
  const displayedSuccessMessage =
    logoutMessage || successMessage

  // Clear both notification sources
  function dismissSuccessMessage() {
    clearLogoutMessage()
    setSuccessMessage('')
  }

  function handleChange(event) {
    const { name, value } = event.target

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }))

    setErrors((previous) => ({
      ...previous,
      [name]: '',
    }))

    setErrorMessage('')
  }

  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting || loading || sessionError) return

    setErrorMessage('')
    dismissSuccessMessage()

    const validationErrors = validateLogin(formData)

    setErrors(validationErrors)

    if (Object.keys(validationErrors).length > 0) {
      return
    }

    const credentials = {
      email: formData.email.trim().toLowerCase(),
      password: formData.password,
    }

    setSubmitting(true)

    try {
      const response = await login(credentials)

      if (!response.success) {
        setErrorMessage(
          response.message || 'Login failed'
        )
        return
      }

      setFormData(initialFormData)

      navigate(
        getDashboardPath(response.data?.role),
        { replace: true }
      )
    } catch (error) {
      const status = error.response?.status
      const response = error.response?.data

      if (status === 400) {
        if (
          response?.data &&
          typeof response.data === 'object'
        ) {
          setErrors(response.data)
        }

        setErrorMessage(
          response?.message ||
            'Please check your login details.'
        )
      } else if (status === 401) {
        setErrorMessage('Invalid email or password')
      } else if (status === 403) {
        clearCsrfToken()

        setErrorMessage(
          'Security token expired or access was denied. Please try again.'
        )
      } else if (!error.response) {
        setErrorMessage(
          'Unable to confirm login. Check your connection and refresh the page to verify your session.'
        )
      } else {
        setErrorMessage(
          'Something went wrong. Please try again later.'
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  // Wait for session verification
  if (loading) {
    return (
      <LoadingSpinner
        message="Checking your session..."
        fullPage
      />
    )
  }

  // Handle session verification failure
  if (sessionError) {
    return (
      <main className="qb-page qb-section">
        <div className="container text-center">
          <AlertMessage
            type="error"
            message={sessionError}
          />

          <Button onClick={restoreSession}>
            Try Again
          </Button>
        </div>
      </main>
    )
  }

  // Redirect already authenticated users
  if (user) {
    return (
      <Navigate
        to={getDashboardPath(user.role)}
        replace
      />
    )
  }

  return (
    <main className="qb-page qb-auth-page">
      <div className="container">
        <div className="row justify-content-center">
          <div className="col-12 col-sm-10 col-md-7 col-lg-5">

            <div className="qb-card qb-auth-card qb-login-card">

              {/* Login page heading */}
              <div className="text-center mb-4">
                <Link to="/" className="qb-brand">
                  Quick
                  <span className="qb-brand-accent">
                    Bite
                  </span>
                </Link>

                <h1 className="h3 mt-3">
                  Welcome back
                </h1>

                <p className="qb-text-muted">
                  Log in to continue to QuickBite.
                </p>
              </div>

              {/* Registration or logout success */}
              <AlertMessage
                type="success"
                message={displayedSuccessMessage}
                onClose={dismissSuccessMessage}
              />

              {/* Login error notification */}
              <AlertMessage
                type="error"
                message={errorMessage}
                onClose={() => setErrorMessage('')}
              />

              {/* Login form */}
              <form onSubmit={handleSubmit} noValidate>

                <InputField
                  label="Email Address"
                  name="email"
                  type="email"
                  value={formData.email}
                  onChange={handleChange}
                  placeholder="Enter your email"
                  error={errors.email}
                  autoComplete="email"
                  maxLength={150}
                  required
                  disabled={submitting}
                />

                <InputField
                  label="Password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  value={formData.password}
                  onChange={handleChange}
                  placeholder="Enter your password"
                  error={errors.password}
                  autoComplete="current-password"
                  required
                  disabled={submitting}
                />

                {/* Show or hide password */}
                <div className="form-check mb-4">
                  <input
                    id="showPassword"
                    type="checkbox"
                    className="form-check-input"
                    checked={showPassword}
                    onChange={(event) =>
                      setShowPassword(event.target.checked)
                    }
                    disabled={submitting}
                  />

                  <label
                    htmlFor="showPassword"
                    className="form-check-label"
                  >
                    Show password
                  </label>
                </div>

                {/* Submit button */}
                <Button
                  type="submit"
                  fullWidth
                  loading={submitting}
                >
                  {submitting ? 'Logging in...' : 'Login'}
                </Button>

              </form>

              {/* Registration navigation */}
              <p className="text-center mt-4 mb-0">
                Don't have an account?{' '}
                <Link
                  to="/register"
                  className="fw-semibold"
                >
                  Create Account
                </Link>
              </p>

              <p className="text-center mt-2 mb-0 small qb-text-muted">
                Own a restaurant?{' '}
                <Link
                  to="/register-owner"
                  className="fw-semibold"
                >
                  Partner with QuickBite
                </Link>
              </p>

              {/* Homepage navigation */}
              <div className="text-center mt-3">
                <Link to="/" className="small">
                  Back to Home
                </Link>
              </div>

            </div>
          </div>
        </div>
      </div>
    </main>
  )
}

export default Login
