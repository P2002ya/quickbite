import { useState, useEffect } from 'react'
import {
  Link,
  Navigate,
  useNavigate,
} from 'react-router-dom'

import Button from '../../components/common/Button'
import InputField from '../../components/common/InputField'
import AlertMessage from '../../components/common/AlertMessage'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import useAuth from '../../hooks/useAuth'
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

  const {
    register,
    registerOwner,
    user,
    loading,
    sessionError,
    restoreSession,
  } = useAuth()

  const [accountType, setAccountType] = useState(
    defaultAccountType === 'RESTAURANT_OWNER'
      ? 'RESTAURANT_OWNER'
      : 'CUSTOMER'
  )
  const [formData, setFormData] = useState(initialFormData)
  const [errors, setErrors] = useState({})
  const [errorMessage, setErrorMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    setAccountType(
      defaultAccountType === 'RESTAURANT_OWNER'
        ? 'RESTAURANT_OWNER'
        : 'CUSTOMER'
    )
  }, [defaultAccountType])

  const isOwnerRegistration = accountType === 'RESTAURANT_OWNER'

  function handleChange(event) {
    const { name, value } = event.target

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }))

    setErrors((previous) => ({
      ...previous,
      [name]: '',
      ...(name === 'password'
        ? { confirmPassword: '' }
        : {}),
    }))

    setErrorMessage('')
  }

  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting || loading || sessionError) return

    setErrorMessage('')

    const validationErrors =
      validateRegistration(formData)

    setErrors(validationErrors)

    if (Object.keys(validationErrors).length > 0) {
      return
    }

    const basePayload = {
      fullName: formData.fullName.trim(),
      email: formData.email.trim().toLowerCase(),
      phone: formData.phone.trim(),
      password: formData.password,
      address: formData.address.trim() || null,
    }

    const registrationData = isOwnerRegistration
      ? {
          ...basePayload,
          pinCode: formData.pinCode.trim() || null,
        }
      : basePayload

    setSubmitting(true)

    try {
      const response = isOwnerRegistration
        ? await registerOwner(registrationData)
        : await register(registrationData)

      if (!response.success) {
        setErrorMessage(
          response.message || 'Registration failed'
        )
        return
      }

      setFormData(initialFormData)

      navigate('/login', {
        replace: true,
        state: {
          successMessage: isOwnerRegistration
            ? 'Restaurant owner account created. Please log in to onboard your restaurant.'
            : 'Registration successful. Please log in.',
        },
      })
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
            'Please check your registration details.'
        )
      } else if (status === 403) {
        clearCsrfToken()

        setErrorMessage(
          'Security token expired or access was denied. Please try again.'
        )
      } else if (!error.response) {
        setErrorMessage(
          'Unable to confirm registration. Check your connection. If registration succeeded, try logging in.'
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
          <div className="col-12 col-md-8 col-lg-6">

            <div className="qb-card qb-auth-card qb-register-card">

              {/* Registration page heading */}
              <div className="text-center mb-4">
                <Link to="/" className="qb-brand">
                  Quick
                  <span className="qb-brand-accent">
                    Bite
                  </span>
                </Link>

                <h1 className="h3 mt-3">
                  {isOwnerRegistration
                    ? 'Register as Restaurant Partner'
                    : 'Create your account'}
                </h1>

                <p className="qb-text-muted">
                  {isOwnerRegistration
                    ? 'Onboard your restaurant and reach local food lovers.'
                    : 'Join QuickBite and enjoy local flavours.'}
                </p>
              </div>

              {/* Account type switcher */}
              <div
                className="btn-group w-100 mb-4"
                role="group"
                aria-label="Choose account type"
              >
                <button
                  type="button"
                  className={`btn ${
                    !isOwnerRegistration
                      ? 'btn-warning fw-semibold'
                      : 'btn-outline-secondary'
                  }`}
                  onClick={() => setAccountType('CUSTOMER')}
                  disabled={submitting}
                >
                  Customer Account
                </button>

                <button
                  type="button"
                  className={`btn ${
                    isOwnerRegistration
                      ? 'btn-warning fw-semibold'
                      : 'btn-outline-secondary'
                  }`}
                  onClick={() => setAccountType('RESTAURANT_OWNER')}
                  disabled={submitting}
                >
                  Restaurant Owner
                </button>
              </div>

              {/* Registration error notification */}
              <AlertMessage
                type="error"
                message={errorMessage}
                onClose={() => setErrorMessage('')}
              />

              {/* Registration form */}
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
                  label="Phone Number"
                  name="phone"
                  type="tel"
                  value={formData.phone}
                  onChange={handleChange}
                  placeholder="Enter your mobile number"
                  error={errors.phone}
                  autoComplete="tel-national"
                  inputMode="numeric"
                  maxLength={10}
                  required
                  disabled={submitting}
                />

                <InputField
                  label="Password"
                  name="password"
                  type="password"
                  value={formData.password}
                  onChange={handleChange}
                  placeholder="Minimum 8 characters"
                  error={errors.password}
                  autoComplete="new-password"
                  required
                  disabled={submitting}
                />

                <InputField
                  label="Confirm Password"
                  name="confirmPassword"
                  type="password"
                  value={formData.confirmPassword}
                  onChange={handleChange}
                  placeholder="Re-enter your password"
                  error={errors.confirmPassword}
                  autoComplete="new-password"
                  required
                  disabled={submitting}
                />

                {isOwnerRegistration && (
                  <InputField
                    label="PIN Code (Optional)"
                    name="pinCode"
                    value={formData.pinCode}
                    onChange={handleChange}
                    placeholder="e.g. 411001"
                    error={errors.pinCode}
                    inputMode="numeric"
                    maxLength={6}
                    disabled={submitting}
                  />
                )}

                {/* Optional delivery/business address */}
                <div className="mb-3">
                  <label
                    htmlFor="address"
                    className="qb-label"
                  >
                    {isOwnerRegistration
                      ? 'Business Contact Address (Optional)'
                      : 'Delivery Address (Optional)'}
                  </label>

                  <textarea
                    id="address"
                    name="address"
                    className={`qb-input ${
                      errors.address
                        ? 'qb-input-error'
                        : ''
                    }`}
                    value={formData.address}
                    onChange={handleChange}
                    placeholder={
                      isOwnerRegistration
                        ? 'Enter your business contact address'
                        : 'Enter your delivery address'
                    }
                    autoComplete="street-address"
                    rows={3}
                    maxLength={500}
                    disabled={submitting}
                    aria-invalid={Boolean(errors.address)}
                    aria-describedby={
                      errors.address
                        ? 'address-error'
                        : undefined
                    }
                  />

                  {errors.address && (
                    <span
                      id="address-error"
                      className="qb-error-text"
                    >
                      {errors.address}
                    </span>
                  )}
                </div>

                {/* Submit button */}
                <Button
                  type="submit"
                  fullWidth
                  loading={submitting}
                >
                  {submitting
                    ? 'Creating Account...'
                    : isOwnerRegistration
                      ? 'Create Owner Account'
                      : 'Create Account'}
                </Button>

              </form>

              {/* Login navigation */}
              <p className="text-center mt-4 mb-0">
                Already have an account?{' '}
                <Link to="/login" className="fw-semibold">
                  Login
                </Link>
              </p>

            </div>
          </div>
        </div>
      </div>
    </main>
  )
}

export default Register
