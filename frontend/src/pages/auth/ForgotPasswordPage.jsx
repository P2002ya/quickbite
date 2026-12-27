import { useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { ArrowLeft, KeyRound, Mail, ShieldCheck, Store } from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import InputField from '../../components/common/InputField'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import { forgotPassword } from '../../api/authApi'
import { clearCsrfToken } from '../../api/csrfService'
import useAuth from '../../hooks/useAuth'
import { validateForgotPasswordEmail } from '../../utils/validation'

function ForgotPasswordPage() {
  const { user, loading } = useAuth()

  const [email, setEmail] = useState('')
  const [errors, setErrors] = useState({})
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (loading) {
    return <LoadingSpinner message="Checking session..." fullPage />
  }

  if (user) {
    const dest =
      user.role === 'ADMIN' ? '/admin' : user.role === 'RESTAURANT_OWNER' ? '/owner' : '/customer'
    return <Navigate to={dest} replace />
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting) return

    setErrorMessage('')
    setSuccessMessage('')

    const validationErrors = validateForgotPasswordEmail(email)
    setErrors(validationErrors)
    if (Object.keys(validationErrors).length > 0) return

    setSubmitting(true)
    try {
      const response = await forgotPassword(email.trim().toLowerCase())
      setSuccessMessage(
        response?.message ||
          'If an active eligible account exists for that email address, a password reset link has been sent.'
      )
    } catch (error) {
      const status = error.response?.status
      const res = error.response?.data
      if (status === 400 && res?.data && typeof res.data === 'object') {
        setErrors(res.data)
      }
      if (status === 403) {
        clearCsrfToken()
      }
      setErrorMessage(
        res?.message ||
          'Unable to process your password recovery request right now. Please try again.'
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="qb-page qb-auth-page">
      <div className="container">
        <div className="mx-auto qb-auth-split" style={{ maxWidth: '920px' }}>
          <aside className="qb-auth-visual">
            <div>
              <Link to="/" className="qb-brand text-white text-decoration-none">
                Quick<span style={{ color: '#ffedd5' }}>Bite</span>
              </Link>
              <h2 className="h3 text-white mt-3 mb-2">
                Secure account recovery for customers &amp; restaurant partners.
              </h2>
              <p className="text-white-50 small mb-4">
                Enter your registered QuickBite email address to request a single-use,
                15-minute password reset link.
              </p>
            </div>

            <div className="d-flex flex-column gap-3 small">
              <div className="d-flex align-items-start gap-2">
                <Mail size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>Reset links are delivered only via configured email and never shown on screen.</span>
              </div>
              <div className="d-flex align-items-start gap-2">
                <KeyRound size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>All prior active sessions are signed out automatically after a successful reset.</span>
              </div>
              <div className="d-flex align-items-start gap-2">
                <Store size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>Supports Customer and Restaurant Partner accounts.</span>
              </div>
              <div className="d-flex align-items-start gap-2">
                <ShieldCheck size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>Administrator self-service reset is disabled for security governance.</span>
              </div>
            </div>
          </aside>

          <section className="p-4 p-md-5 bg-white">
            <div className="mb-4">
              <p className="qb-text-primary fw-bold small mb-1">ACCOUNT RECOVERY</p>
              <h1 className="h3 mb-1">Forgot Password</h1>
              <p className="qb-text-muted small mb-0">
                Enter the email registered with your customer or restaurant partner account.
              </p>
            </div>

            <AlertMessage
              type="success"
              message={successMessage}
              onClose={() => setSuccessMessage('')}
            />
            <AlertMessage
              type="error"
              message={errorMessage}
              onClose={() => setErrorMessage('')}
            />

            <form onSubmit={handleSubmit} noValidate>
              <InputField
                label="Registered Email Address"
                name="email"
                type="email"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value)
                  setErrors({})
                  setErrorMessage('')
                }}
                placeholder="you@example.com"
                error={errors.email}
                autoComplete="email"
                maxLength={150}
                required
                disabled={submitting}
              />

              <Button type="submit" fullWidth loading={submitting} className="mt-2">
                {submitting ? 'Sending Reset Link...' : 'Send Recovery Link'}
              </Button>
            </form>

            <hr className="my-4" />

            <div className="d-flex flex-column gap-2 text-center small">
              <Link
                to="/login"
                className="fw-semibold text-decoration-none d-inline-flex align-items-center justify-content-center gap-1"
              >
                <ArrowLeft size={15} aria-hidden="true" />
                <span>Back to Sign In</span>
              </Link>
              <p className="qb-text-muted mb-0">
                Need a new account?{' '}
                <Link to="/register" className="fw-semibold">
                  Customer Register
                </Link>{' '}
                ·{' '}
                <Link to="/register-owner" className="fw-semibold">
                  Partner Register
                </Link>
              </p>
            </div>
          </section>
        </div>
      </div>
    </main>
  )
}

export default ForgotPasswordPage
