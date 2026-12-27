import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { AlertTriangle, Eye, EyeOff, KeyRound, ShieldCheck } from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import { resetPassword } from '../../api/authApi'
import { clearCsrfToken } from '../../api/csrfService'
import { validateResetPasswordForm } from '../../utils/validation'

function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const token = (searchParams.get('token') || '').trim()

  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showNew, setShowNew] = useState(false)
  const [showConfirm, setShowConfirm] = useState(false)
  const [errors, setErrors] = useState({})
  const [errorMessage, setErrorMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting || !token) return

    setErrorMessage('')
    const validationErrors = validateResetPasswordForm({ newPassword, confirmPassword })
    setErrors(validationErrors)
    if (Object.keys(validationErrors).length > 0) return

    setSubmitting(true)
    try {
      const response = await resetPassword({ token, newPassword })
      navigate('/login', {
        replace: true,
        state: {
          successMessage:
            response?.message ||
            'Your password has been reset successfully. Please sign in with your new password.',
        },
      })
    } catch (error) {
      if (error.response?.status === 403) {
        clearCsrfToken()
      }
      const res = error.response?.data
      if (error.response?.status === 400 && res?.data && typeof res.data === 'object') {
        setErrors(res.data)
      }
      setErrorMessage(
        res?.message ||
          'This reset link is invalid or expired. Request a new password reset link.'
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
                Set a strong new password for your QuickBite account.
              </h2>
              <p className="text-white-50 small mb-4">
                Your reset token can be used only once within 15 minutes and expires automatically.
              </p>
            </div>

            <div className="d-flex flex-column gap-3 small">
              <div className="d-flex align-items-start gap-2">
                <KeyRound size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>Passwords require 8 to 72 characters and are hashed with BCrypt.</span>
              </div>
              <div className="d-flex align-items-start gap-2">
                <ShieldCheck size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>All previously active sessions become invalid immediately after reset.</span>
              </div>
            </div>
          </aside>

          <section className="p-4 p-md-5 bg-white">
            <div className="mb-4">
              <p className="qb-text-primary fw-bold small mb-1">PASSWORD RESET</p>
              <h1 className="h3 mb-1">Choose New Password</h1>
              <p className="qb-text-muted small mb-0">
                Enter and confirm your new password below.
              </p>
            </div>

            {!token ? (
              <div className="alert alert-warning rounded-4 d-flex flex-column gap-2" role="alert">
                <div className="d-flex align-items-center gap-2 fw-semibold">
                  <AlertTriangle size={18} aria-hidden="true" />
                  <span>Missing password reset token</span>
                </div>
                <p className="small mb-2">
                  This link does not contain a valid password recovery token. Request a fresh link
                  from the Forgot Password page.
                </p>
                <div className="d-flex flex-wrap gap-2">
                  <Link to="/forgot-password" className="btn btn-sm btn-warning fw-semibold">
                    Request New Link
                  </Link>
                  <Link to="/login" className="btn btn-sm btn-outline-dark">
                    Back to Sign In
                  </Link>
                </div>
              </div>
            ) : (
              <>
                <AlertMessage
                  type="error"
                  message={errorMessage}
                  onClose={() => setErrorMessage('')}
                />

                <form onSubmit={handleSubmit} noValidate>
                  <div className="mb-3">
                    <label htmlFor="resetNewPassword" className="qb-label">
                      New Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="resetNewPassword"
                        type={showNew ? 'text' : 'password'}
                        className={`form-control qb-input ${errors.newPassword ? 'qb-input-error' : ''}`}
                        style={{ borderTopRightRadius: 0, borderBottomRightRadius: 0 }}
                        value={newPassword}
                        onChange={(e) => {
                          setNewPassword(e.target.value)
                          setErrors((prev) => ({ ...prev, newPassword: '' }))
                          setErrorMessage('')
                        }}
                        placeholder="At least 8 characters"
                        autoComplete="new-password"
                        required
                        disabled={submitting}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary d-inline-flex align-items-center"
                        aria-label={showNew ? 'Hide new password' : 'Show new password'}
                        disabled={submitting}
                        onClick={() => setShowNew((prev) => !prev)}
                      >
                        {showNew ? <EyeOff size={18} /> : <Eye size={18} />}
                      </button>
                    </div>
                    <div className="form-text">Use 8–72 characters.</div>
                    {errors.newPassword && (
                      <span className="qb-error-text">{errors.newPassword}</span>
                    )}
                  </div>

                  <div className="mb-3">
                    <label htmlFor="resetConfirmPassword" className="qb-label">
                      Confirm New Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="resetConfirmPassword"
                        type={showConfirm ? 'text' : 'password'}
                        className={`form-control qb-input ${errors.confirmPassword ? 'qb-input-error' : ''}`}
                        style={{ borderTopRightRadius: 0, borderBottomRightRadius: 0 }}
                        value={confirmPassword}
                        onChange={(e) => {
                          setConfirmPassword(e.target.value)
                          setErrors((prev) => ({ ...prev, confirmPassword: '' }))
                          setErrorMessage('')
                        }}
                        placeholder="Re-enter your new password"
                        autoComplete="new-password"
                        required
                        disabled={submitting}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary d-inline-flex align-items-center"
                        aria-label={
                          showConfirm
                            ? 'Hide password confirmation'
                            : 'Show password confirmation'
                        }
                        disabled={submitting}
                        onClick={() => setShowConfirm((prev) => !prev)}
                      >
                        {showConfirm ? <EyeOff size={18} /> : <Eye size={18} />}
                      </button>
                    </div>
                    {errors.confirmPassword && (
                      <span className="qb-error-text">{errors.confirmPassword}</span>
                    )}
                  </div>

                  <Button type="submit" fullWidth loading={submitting} className="mt-2">
                    {submitting ? 'Resetting Password...' : 'Reset Password'}
                  </Button>
                </form>

                <hr className="my-4" />
                <p className="small text-center mb-0">
                  Link expired?{' '}
                  <Link to="/forgot-password" className="fw-semibold">
                    Request another reset link
                  </Link>
                </p>
              </>
            )}
          </section>
        </div>
      </div>
    </main>
  )
}

export default ResetPasswordPage
