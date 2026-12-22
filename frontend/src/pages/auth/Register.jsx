import { useState, useEffect } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { CheckCircle2, Eye, EyeOff, Store, UserCheck } from 'lucide-react'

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
import { validateRegistration } from '../../utils/validation'
import { clearCsrfToken } from '../../api/csrfService'

const initialFormData = {
  fullName: '',
  email: '',
  phone: '',
  password: '',
  confirmPassword: '',
  address: '',
  pinCode: '',
}

function getDashboardPath(role) {
  if (role === 'ADMIN') return '/admin'
  if (role === 'RESTAURANT_OWNER') return '/owner'
  if (role === 'CUSTOMER') return '/customer'
  return '/unauthorized'
}

function Register({ defaultAccountType = 'CUSTOMER' }) {
  const navigate = useNavigate()
  const location = useLocation()
  const {
    register,
    registerOwner,
    login,
    user,
    loading,
    sessionError,
    restoreSession,
  } = useAuth()

  const [accountType, setAccountType] = useState(
    defaultAccountType === 'RESTAURANT_OWNER' ? 'RESTAURANT_OWNER' : 'CUSTOMER'
  )
  const [formData, setFormData] = useState(initialFormData)
  const [errors, setErrors] = useState({})
  const [errorMessage, setErrorMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [pendingIntent, setPendingIntent] = useState(() => readPendingCartIntent())

  useEffect(() => {
    setAccountType(
      defaultAccountType === 'RESTAURANT_OWNER' ? 'RESTAURANT_OWNER' : 'CUSTOMER'
    )
    setPendingIntent(readPendingCartIntent())
  }, [defaultAccountType, location.key])

  const safeReturnTo = isSafeInternalPath(location.state?.returnTo)
    ? location.state.returnTo
    : pendingIntent && isSafeInternalPath(pendingIntent.returnTo)
      ? pendingIntent.returnTo
      : null

  function handleCancelPending() {
    clearPendingCartIntent()
    setPendingIntent(null)
  }

  const isOwnerRegistration = accountType === 'RESTAURANT_OWNER'

  function handleChange(event) {
    const { name, value } = event.target
    setFormData((previous) => ({ ...previous, [name]: value }))
    setErrors((previous) => ({
      ...previous,
      [name]: '',
      ...(name === 'password' ? { confirmPassword: '' } : {}),
    }))
    setErrorMessage('')
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting || loading || sessionError) return

    setErrorMessage('')
    const validationErrors = validateRegistration(formData)
    setErrors(validationErrors)
    if (Object.keys(validationErrors).length > 0) return

    const basePayload = {
      fullName: formData.fullName.trim(),
      email: formData.email.trim().toLowerCase(),
      phone: formData.phone.trim(),
      password: formData.password,
      address: formData.address.trim() || null,
    }

    const registrationData = isOwnerRegistration
      ? { ...basePayload, pinCode: formData.pinCode.trim() || null }
      : basePayload

    setSubmitting(true)
    try {
      const response = isOwnerRegistration
        ? await registerOwner(registrationData)
        : await register(registrationData)

      if (!response.success) {
        setErrorMessage(response.message || 'Registration failed')
        return
      }

      setFormData(initialFormData)

      if (isOwnerRegistration) {
        clearPendingCartIntent()
        navigate('/login', {
          replace: true,
          state: {
            successMessage:
              'Restaurant partner account created. Log in to submit your restaurant for approval.',
          },
        })
        return
      }

      // Automatically authenticate newly registered customers so intended ordering resumes seamlessly
      try {
        const loginResponse = await login({
          email: basePayload.email,
          password: registrationData.password,
        })
        if (loginResponse?.success && loginResponse.data?.role === 'CUSTOMER') {
          const target = isSafeInternalPath(safeReturnTo) ? safeReturnTo : '/customer'
          navigate(target, { replace: true })
          return
        }
      } catch {
        // Fallback to manual login while preserving the safe return destination
      }

      navigate('/login', {
        replace: true,
        state: {
          returnTo: safeReturnTo,
          successMessage: 'Customer account created! Sign in to continue ordering.',
        },
      })
    } catch (error) {
      const status = error.response?.status
      const response = error.response?.data

      if (status === 400) {
        if (response?.data && typeof response.data === 'object') {
          setErrors(response.data)
        }
        setErrorMessage(response?.message || 'Please check your registration details.')
      } else if (status === 403) {
        clearCsrfToken()
        setErrorMessage('Security token expired or access was denied. Please try again.')
      } else if (!error.response) {
        setErrorMessage(
          'Unable to confirm registration. Check your connection before trying again.'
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
        <div className="mx-auto qb-auth-split" style={{ maxWidth: '1040px' }}>
          {/* Visual Role-Specific Guidance Panel */}
          <aside className={`qb-auth-visual ${isOwnerRegistration ? 'qb-auth-visual--partner' : ''}`}>
            <div>
              <Link to="/" className="qb-brand text-white text-decoration-none">
                Quick<span style={{ color: '#ffedd5' }}>Bite</span>
              </Link>

              <span className="badge rounded-pill text-bg-light text-dark ms-2">
                {isOwnerRegistration ? 'Partner Portal' : 'Customer Sign Up'}
              </span>

              <h2 className="h3 text-white mt-3 mb-2">
                {isOwnerRegistration
                  ? 'Grow your kitchen with QuickBite'
                  : 'Order local favourites with total clarity'}
              </h2>

              <p className="text-white-50 small mb-3">
                {isOwnerRegistration
                  ? 'Onboard your restaurant in minutes. Once verified by our admin team, publish live menus, set delivery PIN codes, and manage incoming orders.'
                  : 'Create your customer account to save delivery details, track live orders, confirm delivery, and earn verified restaurant reviews.'}
              </p>
            </div>

            <img
              src={isOwnerRegistration ? '/images/food/veg-thali.jpg' : '/images/food/chicken-biryani.jpg'}
              alt={isOwnerRegistration ? 'Partner restaurant dining platter' : 'Authentic saffron dum biryani'}
              className="qb-auth-visual__photo my-3"
            />

            <div className="d-flex flex-column gap-2 small">
              {isOwnerRegistration ? (
                <>
                  <div className="d-flex align-items-center gap-2">
                    <CheckCircle2 size={16} aria-hidden="true" />
                    <span>Step 1: Create your partner account</span>
                  </div>
                  <div className="d-flex align-items-center gap-2">
                    <CheckCircle2 size={16} aria-hidden="true" />
                    <span>Step 2: Submit kitchen &amp; delivery PIN areas on /owner</span>
                  </div>
                  <div className="d-flex align-items-center gap-2">
                    <CheckCircle2 size={16} aria-hidden="true" />
                    <span>Step 3: Go live immediately upon Admin approval</span>
                  </div>
                </>
              ) : (
                <>
                  <div className="d-flex align-items-center gap-2">
                    <CheckCircle2 size={16} aria-hidden="true" />
                    <span>Budget-conscious meal builder &amp; Smart Concierge</span>
                  </div>
                  <div className="d-flex align-items-center gap-2">
                    <CheckCircle2 size={16} aria-hidden="true" />
                    <span>Intelligent Cart Guardian price &amp; stock protection</span>
                  </div>
                  <div className="d-flex align-items-center gap-2">
                    <CheckCircle2 size={16} aria-hidden="true" />
                    <span>Printable receipts &amp; one-click Smart Reorder</span>
                  </div>
                </>
              )}
            </div>
          </aside>

          {/* Form Panel */}
          <section className="p-4 p-md-5 bg-white">
            <div className="mb-3">
              <h1 className="h3 mb-1">
                {isOwnerRegistration ? 'Register as Restaurant Partner' : 'Create Customer Account'}
              </h1>
              <p className="qb-text-muted small mb-0">
                Choose how you want to use QuickBite below.
              </p>
            </div>

            <div className="btn-group w-100 mb-4" role="group" aria-label="Choose account type">
              <button
                type="button"
                className={`btn d-inline-flex align-items-center justify-content-center gap-2 ${
                  !isOwnerRegistration ? 'btn-warning fw-semibold' : 'btn-outline-secondary'
                }`}
                onClick={() => setAccountType('CUSTOMER')}
                disabled={submitting}
              >
                <UserCheck size={16} aria-hidden="true" />
                <span>Customer</span>
              </button>

              <button
                type="button"
                className={`btn d-inline-flex align-items-center justify-content-center gap-2 ${
                  isOwnerRegistration ? 'btn-warning fw-semibold' : 'btn-outline-secondary'
                }`}
                onClick={() => setAccountType('RESTAURANT_OWNER')}
                disabled={submitting}
              >
                <Store size={16} aria-hidden="true" />
                <span>Restaurant Owner</span>
              </button>
            </div>

            <AlertMessage type="error" message={errorMessage} onClose={() => setErrorMessage('')} />

            {!isOwnerRegistration && pendingIntent && (
              <div
                className="alert alert-warning d-flex align-items-center justify-content-between gap-2 py-2 px-3 small"
                role="status"
              >
                <span>
                  Create your customer account to add{' '}
                  <strong>{pendingIntent.name}</strong> to your cart automatically.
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
                label="Full Name"
                name="fullName"
                value={formData.fullName}
                onChange={handleChange}
                placeholder="Enter your full name"
                error={errors.fullName}
                autoComplete="name"
                maxLength={100}
                required
                disabled={submitting}
              />

              <div className="row g-3">
                <div className="col-12 col-md-6">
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
                </div>
                <div className="col-12 col-md-6">
                  <InputField
                    label="Phone Number"
                    name="phone"
                    type="tel"
                    value={formData.phone}
                    onChange={handleChange}
                    placeholder="10-digit mobile number"
                    error={errors.phone}
                    autoComplete="tel-national"
                    inputMode="numeric"
                    maxLength={10}
                    required
                    disabled={submitting}
                  />
                </div>
              </div>

              <div className="row g-3">
                <div className="col-12 col-md-6">
                  <div className="mb-3">
                    <label htmlFor="password" className="qb-label">
                      Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="password"
                        name="password"
                        type={showPassword ? 'text' : 'password'}
                        className={`form-control qb-input ${errors.password ? 'qb-input-error' : ''}`}
                        style={{ borderTopRightRadius: 0, borderBottomRightRadius: 0 }}
                        value={formData.password}
                        onChange={handleChange}
                        placeholder="Minimum 8 chars"
                        autoComplete="new-password"
                        required
                        disabled={submitting}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary d-inline-flex align-items-center"
                        aria-label={showPassword ? 'Hide password' : 'Show password'}
                        onClick={() => setShowPassword((prev) => !prev)}
                      >
                        {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                      </button>
                    </div>
                    {errors.password && <span className="qb-error-text">{errors.password}</span>}
                    <small className="qb-text-muted d-block mt-1">
                      Use 8 to 72 characters.
                    </small>
                  </div>
                </div>

                <div className="col-12 col-md-6">
                  <div className="mb-3">
                    <label htmlFor="confirmPassword" className="qb-label">
                      Confirm Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="confirmPassword"
                        name="confirmPassword"
                        type={showConfirmPassword ? 'text' : 'password'}
                        className={`form-control qb-input ${
                          errors.confirmPassword ? 'qb-input-error' : ''
                        }`}
                        style={{ borderTopRightRadius: 0, borderBottomRightRadius: 0 }}
                        value={formData.confirmPassword}
                        onChange={handleChange}
                        placeholder="Re-enter password"
                        autoComplete="new-password"
                        required
                        disabled={submitting}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary d-inline-flex align-items-center"
                        aria-label={
                          showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'
                        }
                        disabled={submitting}
                        onClick={() => setShowConfirmPassword((prev) => !prev)}
                      >
                        {showConfirmPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                      </button>
                    </div>
                    {errors.confirmPassword && (
                      <span className="qb-error-text">{errors.confirmPassword}</span>
                    )}
                  </div>
                </div>
              </div>

              {isOwnerRegistration && (
                <InputField
                  label="Kitchen PIN Code (Optional)"
                  name="pinCode"
                  value={formData.pinCode}
                  onChange={handleChange}
                  placeholder="e.g. 411004"
                  error={errors.pinCode}
                  inputMode="numeric"
                  maxLength={6}
                  disabled={submitting}
                />
              )}

              <div className="mb-3">
                <label htmlFor="address" className="qb-label">
                  {isOwnerRegistration
                    ? 'Business Contact Address (Optional)'
                    : 'Delivery Address (Optional)'}
                </label>
                <textarea
                  id="address"
                  name="address"
                  className={`qb-input ${errors.address ? 'qb-input-error' : ''}`}
                  value={formData.address}
                  onChange={handleChange}
                  placeholder={
                    isOwnerRegistration
                      ? 'Shop / street / locality'
                      : 'Flat / building / street / landmark'
                  }
                  autoComplete="street-address"
                  rows={2}
                  maxLength={500}
                  disabled={submitting}
                />
                {errors.address && <span className="qb-error-text">{errors.address}</span>}
              </div>

              <Button type="submit" fullWidth loading={submitting}>
                {submitting
                  ? 'Creating Account...'
                  : isOwnerRegistration
                    ? 'Create Partner Account'
                    : 'Create Customer Account'}
              </Button>
            </form>

            <p className="text-center small mt-4 mb-0">
              Already registered?{' '}
              <Link
                to="/login"
                state={safeReturnTo ? { returnTo: safeReturnTo } : undefined}
                className="fw-semibold"
              >
                Sign In
              </Link>
            </p>
          </section>
        </div>
      </div>
    </main>
  )
}

export default Register
