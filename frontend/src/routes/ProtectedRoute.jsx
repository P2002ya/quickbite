
import { Navigate } from 'react-router-dom'

import useAuth from '../hooks/useAuth'
import LoadingSpinner from '../components/common/LoadingSpinner'
import AlertMessage from '../components/common/AlertMessage'
import Button from '../components/common/Button'

function ProtectedRoute({ children, allowedRoles = [] }) {

  const {
    user,
    loading,
    sessionError,
    isAuthenticated,
    restoreSession,
  } = useAuth()

  // Wait until session verification is complete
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

  // Redirect unauthenticated users
  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace />
  }

  // Verify the authenticated user's role
  if (
    allowedRoles.length > 0 &&
    !allowedRoles.includes(user.role)
  ) {
    return <Navigate to="/unauthorized" replace />
  }

  // Allow authorized users to access the page
  return children
}

export default ProtectedRoute
