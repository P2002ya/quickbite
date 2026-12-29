
import {
  createContext,
  useState,
  useEffect,
  useCallback,
  useRef,
} from 'react'

import {
  registerUser,
  registerOwnerUser,
  loginUser,
  logoutUser,
  getCurrentUser,
} from '../api/authApi'

import { clearCsrfToken } from '../api/csrfService'

export const AuthContext = createContext(null)

// Validate authenticated user responses
function isValidUserResponse(response) {
  const user = response?.data

  return (
    response?.success === true &&
    user != null &&
    Number.isSafeInteger(user.id) &&
    user.id > 0 &&
    typeof user.fullName === 'string' &&
    typeof user.email === 'string' &&
    ['CUSTOMER', 'RESTAURANT_OWNER', 'ADMIN'].includes(user.role) &&
    user.active === true
  )
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)
  const [sessionError, setSessionError] = useState(null)

  // Temporary logout notification
  const [logoutMessage, setLogoutMessage] = useState('')

  // Track session verification requests
  const requestVersion = useRef(0)

  // Prevent overlapping authentication operations
  const authOperation = useRef(false)

  // Clear the logout notification
  function clearLogoutMessage() {
    setLogoutMessage('')
  }

  const updateUserSnapshot = useCallback((nextUser) => {
    if (nextUser && isValidUserResponse({ success: true, data: nextUser })) {
      setUser(nextUser)
    }
  }, [])

  // Restore the existing server-side session
  const restoreSession = useCallback(async () => {
    if (authOperation.current) return

    const currentVersion = ++requestVersion.current

    setLoading(true)
    setSessionError(null)

    try {
      const response = await getCurrentUser()

      if (currentVersion !== requestVersion.current) {
        return
      }

      if (!isValidUserResponse(response)) {
        throw new Error('Invalid session response')
      }

      setUser(response.data)
    } catch (error) {
      if (currentVersion !== requestVersion.current) {
        return
      }

      setUser(null)

      if (error.response?.status === 401) {
        clearCsrfToken()
      } else {
        setSessionError(
          'Unable to verify your session. Please try again.'
        )
      }
    } finally {
      if (currentVersion === requestVersion.current) {
        setLoading(false)
      }
    }
  }, [])

  // Verify session when the application starts
  useEffect(() => {
    restoreSession()

    return () => {
      requestVersion.current++
    }
  }, [restoreSession])

  // Register a new customer
  async function register(userData) {
    if (authOperation.current) {
      throw new Error(
        'An authentication operation is already in progress.'
      )
    }

    authOperation.current = true

    clearLogoutMessage()

    try {
      const response = await registerUser(userData)

      if (
        !isValidUserResponse(response) ||
        response.data.role !== 'CUSTOMER'
      ) {
        throw new Error('Invalid registration response')
      }

      return response
    } finally {
      authOperation.current = false
    }
  }

  // Register a new restaurant owner
  async function registerOwner(ownerData) {
    if (authOperation.current) {
      throw new Error(
        'An authentication operation is already in progress.'
      )
    }

    authOperation.current = true

    clearLogoutMessage()

    try {
      const response = await registerOwnerUser(ownerData)

      if (
        !isValidUserResponse(response) ||
        response.data.role !== 'RESTAURANT_OWNER'
      ) {
        throw new Error('Invalid registration response')
      }

      return response
    } finally {
      authOperation.current = false
    }
  }

  // Authenticate an existing user
  async function login(credentials) {
    if (authOperation.current) {
      throw new Error(
        'An authentication operation is already in progress.'
      )
    }

    authOperation.current = true
    requestVersion.current++

    clearLogoutMessage()

    try {
      const response = await loginUser(credentials)

      if (!isValidUserResponse(response)) {
        throw new Error('Invalid login response')
      }

      setUser(response.data)
      setSessionError(null)

      return response
    } finally {
      authOperation.current = false
      setLoading(false)
    }
  }

  // End the authenticated session
  async function logout() {
    if (authOperation.current) {
      throw new Error(
        'An authentication operation is already in progress.'
      )
    }

    authOperation.current = true
    requestVersion.current++

    clearLogoutMessage()

    try {
      const response = await logoutUser()

      if (response?.success !== true) {
        throw new Error('Invalid logout response')
      }

      // Set notification before clearing authentication
      setLogoutMessage(
        'You have been logged out successfully.'
      )

      setUser(null)
      setSessionError(null)

      return response
    } catch (error) {
      // Session has already expired
      if (error.response?.status === 401) {
        clearCsrfToken()

        setLogoutMessage(
          'You have been logged out successfully.'
        )

        setUser(null)
        setSessionError(null)

        return
      }

      // Discard an invalid or expired CSRF token
      if (error.response?.status === 403) {
        clearCsrfToken()
      }

      // Preserve authentication on unconfirmed logout
      throw error
    } finally {
      authOperation.current = false
      setLoading(false)
    }
  }

  // Derived authentication state
  const isAuthenticated = Boolean(user)

  const isCustomer = user?.role === 'CUSTOMER'

  const isOwner = user?.role === 'RESTAURANT_OWNER'

  const isAdmin = user?.role === 'ADMIN'

  // Shared authentication context
  const value = {
    user,
    loading,
    sessionError,
    isAuthenticated,
    isCustomer,
    isOwner,
    isAdmin,
    logoutMessage,
    clearLogoutMessage,
    register,
    registerOwner,
    login,
    logout,
    restoreSession,
    updateUserSnapshot,
  }

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  )
}
