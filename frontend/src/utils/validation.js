
// Registration validation
export function validateRegistration(formData) {
  const errors = {}

  const fullName = formData.fullName.trim()
  const email = formData.email.trim()
  const phone = formData.phone.trim()
  const password = formData.password
  const confirmPassword = formData.confirmPassword
  const address = formData.address.trim()

  // Full name validation
  if (!fullName) {
    errors.fullName = 'Full name is required'
  } else if (fullName.length > 100) {
    errors.fullName =
      'Full name must not exceed 100 characters'
  }

  // Email validation
  if (!email) {
    errors.email = 'Email is required'
  } else if (email.length > 150) {
    errors.email =
      'Email must not exceed 150 characters'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = 'Enter a valid email address'
  }

  // Indian mobile number validation
  if (!phone) {
    errors.phone = 'Phone number is required'
  } else if (!/^[6-9][0-9]{9}$/.test(phone)) {
    errors.phone =
      'Enter a valid 10-digit Indian mobile number'
  }

  // Password validation
  if (!password.trim()) {
    errors.password = 'Password is required'
  } else if (password.length < 8) {
    errors.password =
      'Password must contain at least 8 characters'
  } else if (
    new TextEncoder().encode(password).length > 72
  ) {
    errors.password =
      'Password must not exceed 72 UTF-8 bytes'
  }

  // Confirm password validation
  if (!confirmPassword) {
    errors.confirmPassword =
      'Please confirm your password'
  } else if (password !== confirmPassword) {
    errors.confirmPassword = 'Passwords do not match'
  }

  // Optional delivery address validation
  if (address.length > 500) {
    errors.address =
      'Address must not exceed 500 characters'
  }

  // Optional 6-digit Indian PIN code validation (used for owner registration)
  const pinCode = (formData.pinCode || '').trim()
  if (pinCode && !/^[1-9][0-9]{5}$/.test(pinCode)) {
    errors.pinCode = 'Enter a valid 6-digit Indian PIN code'
  }

  return errors
}

// Login validation
export function validateLogin(formData) {
  const errors = {}

  const email = formData.email.trim()
  const password = formData.password

  // Email validation
  if (!email) {
    errors.email = 'Email is required'
  } else if (email.length > 150) {
    errors.email =
      'Email must not exceed 150 characters'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = 'Enter a valid email address'
  }

  // Password validation
  if (!password.trim()) {
    errors.password = 'Password is required'
  } else if (
    new TextEncoder().encode(password).length > 72
  ) {
    errors.password =
      'Password must not exceed 72 UTF-8 bytes'
  }

  return errors
}

export function validateForgotPasswordEmail(email) {
  const errors = {}
  const clean = (email || '').trim()
  if (!clean) {
    errors.email = 'Email address is required'
  } else if (clean.length > 150) {
    errors.email = 'Email must not exceed 150 characters'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(clean)) {
    errors.email = 'Enter a valid email address'
  }
  return errors
}

export function validateResetPasswordForm({ newPassword, confirmPassword }) {
  const errors = {}
  if (!newPassword || !newPassword.trim()) {
    errors.newPassword = 'New password is required'
  } else if (newPassword.length < 8) {
    errors.newPassword = 'New password must contain at least 8 characters'
  } else if (new TextEncoder().encode(newPassword).length > 72) {
    errors.newPassword = 'Password must not exceed 72 UTF-8 bytes'
  }

  if (!confirmPassword) {
    errors.confirmPassword = 'Please confirm your new password'
  } else if (newPassword !== confirmPassword) {
    errors.confirmPassword = 'Passwords do not match'
  }
  return errors
}
