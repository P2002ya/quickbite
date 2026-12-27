
import axiosClient from './axiosClient'

import {
  getCsrfHeaders,
  clearCsrfToken,
  refreshCsrfToken,
} from './csrfService'

// Register a new customer
export async function registerUser(userData) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.post(
    '/auth/register',
    userData,
    { headers }
  )

  return response.data
}

// Register a new restaurant owner
export async function registerOwnerUser(ownerData) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.post(
    '/auth/register-owner',
    ownerData,
    { headers }
  )

  return response.data
}

// Authenticate an existing user
export async function loginUser(credentials) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.post(
    '/auth/login',
    credentials,
    { headers }
  )

  await refreshTokenAfterAuthChange()

  return response.data
}

// Initiate self-service email password recovery (customer & partner)
export async function forgotPassword(email) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    '/auth/forgot-password',
    { email },
    { headers }
  )
  return response.data
}

// Complete single-use token password reset
export async function resetPassword({ token, newPassword }) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    '/auth/reset-password',
    { token, newPassword },
    { headers }
  )
  return response.data
}

// Retrieve the currently authenticated user
export async function getCurrentUser() {
  const response = await axiosClient.get('/auth/me')

  return response.data
}

// End the authenticated session
export async function logoutUser() {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.post(
    '/auth/logout',
    null,
    { headers }
  )

  await refreshTokenAfterAuthChange()

  return response.data
}

// Refresh CSRF token after login or logout
async function refreshTokenAfterAuthChange() {
  try {
    await refreshCsrfToken()
  } catch {
    clearCsrfToken()
  }
}
