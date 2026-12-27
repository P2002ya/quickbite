import { useState, useEffect } from 'react'
import {
  Link,
  Navigate,
  useNavigate,
  useLocation,
} from 'react-router-dom'
import { Eye, EyeOff, ShieldCheck, Sparkles, Utensils } from 'lucide-react'

import Button from '../../components/common/Button'
import InputField from '../../components/common/InputField'
import AlertMessage from '../../components/common/AlertMessage'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import useAuth from '../../hooks/useAuth'
import {
  clearPendingCartIntent,
  isSafeInternalPath,
  readPendingCartIntent,
} from '../../context/CartContext'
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

  const [formData, setFormData] = useState(initialFormData)
  const [errors, setErrors] = useState({})
  const [errorMessage, setErrorMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const [successMessage, setSuccessMessage] = useState(location.state?.successMessage || '')
  const [pendingIntent, setPendingIntent] = useState(() => readPendingCartIntent())

  useEffect(() => {
    setSuccessMessage(location.state?.successMessage || '')
    setPendingIntent(readPendingCartIntent())
  }, [location.key, location.state?.successMessage])

  const safeReturnTo = isSafeInternalPath(location.state?.returnTo)
    ? location.state.returnTo
    : pendingIntent && isSafeInternalPath(pendingIntent.returnTo)
      ? pendingIntent.returnTo
      : null

  function handleCancelPending() {
    clearPendingCartIntent()
    setPendingIntent(null)
  }

  const displayedSuccessMessage = logoutMessage || successMessage

  function dismissSuccessMessage() {
    clearLogoutMessage()
    setSuccessMessage('')
  }

  function handleChange(event) {
    const { name, value } = event.target
    setFormData((previous) => ({ ...previous, [name]: value }))
    setErrors((previous) => ({ ...previous, [name]: '' }))
    setErrorMessage('')
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting || loading || sessionError) return

    setErrorMessage('')
    dismissSuccessMessage()

    const validationErrors = validateLogin(formData)
    setErrors(validationErrors)
    if (Object.keys(validationErrors).length > 0) return

    const credentials = {
      email: formData.email.trim().toLowerCase(),
      password: formData.password,
    }

    setSubmitting(true)
    try {
      const response = await login(credentials)
      if (!response.success) {
        setErrorMessage(response.message || 'Login failed')
        return
      }

      setFormData(initialFormData)

      const role = response.data?.role
      const target =
        role === 'CUSTOMER' && isSafeInternalPath(safeReturnTo)
          ? safeReturnTo
          : getDashboardPath(role)

      navigate(target, { replace: true })
    } catch (error) {
      const status = error.response?.status
      const response = error.response?.data

      if (status === 400) {
        if (response?.data && typeof response.data === 'object') {
          setErrors(response.data)
        }
        setErrorMessage(response?.message || 'Please check your login details.')
      } else if (status === 401) {
        setErrorMessage('Invalid email or password')
      } else if (status === 403) {
        clearCsrfToken()
        setErrorMessage('Security token expired or access was denied. Please try again.')
      } else if (!error.response) {
        setErrorMessage(
          'Unable to confirm login. Check your connection and refresh the page to verify your session.'
        )
      } else {
        setErrorMessage('Something went wrong. Please try again later.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) {
    return <LoadingSpinner message="Checking your session..." fullPage />
  }

  if (sessionError) {
    return (
      <main className="qb-page qb-section">
        <div className="container text-center">
          <AlertMessage type="error" message={sessionError} />
          <Button onClick={restoreSession}>Try Again</Button>
        </div>
      </main>
    )
  }

  if (user) {
    const redirectTarget =
      user.role === 'CUSTOMER' && isSafeInternalPath(safeReturnTo)
        ? safeReturnTo
        : getDashboardPath(user.role)
    return <Navigate to={redirectTarget} replace />
  }

  return (
    <main className="qb-page qb-auth-page">
      <div className="container">
        <div className="mx-auto qb-auth-split" style={{ maxWidth: '960px' }}>
          {/* Visual brand panel */}
          <aside className="qb-auth-visual">
            <div>
              <Link to="/" className="qb-brand text-white text-decoration-none">
                Quick<span style={{ color: '#ffedd5' }}>Bite</span>
              </Link>
              <h2 className="h3 text-white mt-3 mb-2">
                Fresh flavours, honest prices, delivered fast.
              </h2>
              <p className="text-white-50 small mb-3">
                Sign in once to unlock persistent carts, live Cart Guardian validation,
                budget meal discovery, and verified local kitchen ordering.
              </p>
            </div>

            <img
              src="/images/food/paneer-butter-masala.jpg"
              alt="Freshly prepared Indian curry dish"
              className="qb-auth-visual__photo my-3"
            />

            <div className="d-flex flex-column gap-2 small">
              <div className="d-flex align-items-center gap-2">
                <ShieldCheck size={16} aria-hidden="true" />
                <span>Server-verified pricing &amp; single-restaurant cart protection</span>
              </div>
              <div className="d-flex align-items-center gap-2">
                <Sparkles size={16} aria-hidden="true" />
                <span>Smart Meal Finder &amp; PIN-code delivery checks</span>
              </div>
              <div className="d-flex align-items-center gap-2">
                <Utensils size={16} aria-hidden="true" />
                <span>One marketplace for customers &amp; restaurant partners</span>
              </div>
            </div>
          </aside>

          {/* Login form panel */}
          <section className="p-4 p-md-5 bg-white">
            <div className="mb-4">
              <p className="qb-text-primary fw-bold small mb-1">ACCOUNT SIGN IN</p>
              <h1 className="h3 mb-1">Welcome back</h1>
              <p className="qb-text-muted small mb-0">
                Sign in with your customer, restaurant partner, or admin account.
              </p>
            </div>

            <AlertMessage
              type="success"
              message={displayedSuccessMessage}
              onClose={dismissSuccessMessage}
            />

            <AlertMessage
              type="error"
              message={errorMessage}
              onClose={() => setErrorMessage('')}
            />

            {pendingIntent && (
              <div
                className="alert alert-warning d-flex align-items-center justify-content-between gap-2 py-2 px-3 small"
                role="status"
              >
                <span>
                  Sign in or create a customer account to add{' '}
                  <strong>{pendingIntent.name}</strong> to your cart.
                </span>
                <button
                  type="button"
                  className="btn btn-sm btn-outline-dark py-0 px-2 flex-shrink-0"
                  onClick={handleCancelPending}
                >
                  Cancel
                </button>
              </div>
            )}

            <form onSubmit={handleSubmit} noValidate>
              <InputField
                label="Email Address"
                name="email"
                type="email"
                value={formData.email}
                onChange={handleChange}
                placeholder="you@example.com"
                error={errors.email}
                autoComplete="email"
                maxLength={150}
                required
                disabled={submitting}
              />

              <div className="mb-3">
                <div className="d-flex justify-content-between align-items-center mb-1">
                  <label htmlFor="password" className="qb-label mb-0">
                    Password <span className="text-danger">*</span>
                  </label>
                  <Link to="/forgot-password" className="small fw-semibold text-decoration-none">
                    Forgot password?
                  </Link>
                </div>
                <div className="input-group">
                  <input
                    id="password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    className={`form-control qb-input ${errors.password ? 'qb-input-error' : ''}`}
                    style={{ borderTopRightRadius: 0, borderBottomRightRadius: 0 }}
                    value={formData.password}
                    onChange={handleChange}
                    placeholder="Enter your password"
                    autoComplete="current-password"
                    required
                    disabled={submitting}
                    aria-invalid={Boolean(errors.password)}
                  />
                  <button
                    type="button"
                    className="btn btn-outline-secondary d-inline-flex align-items-center"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                    disabled={submitting}
                    onClick={() => setShowPassword((prev) => !prev)}
                  >
                    {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
                {errors.password && (
                  <span className="qb-error-text">{errors.password}</span>
                )}
              </div>

              <Button type="submit" fullWidth loading={submitting} className="mt-2">
                {submitting ? 'Signing in...' : 'Sign In'}
              </Button>
            </form>

            <hr className="my-4" />

            <p className="small text-center mb-2">
              New to QuickBite?{' '}
              <Link
                to="/register"
                state={safeReturnTo ? { returnTo: safeReturnTo } : undefined}
                className="fw-semibold"
              >
                Create Customer Account
              </Link>
            </p>
            <p className="small text-center qb-text-muted mb-0">
              Own a local kitchen?{' '}
              <Link to="/register-owner" className="fw-semibold">
                Register as Restaurant Partner
              </Link>
            </p>
          </section>
        </div>
      </div>
    </main>
  )
}

export default Login
