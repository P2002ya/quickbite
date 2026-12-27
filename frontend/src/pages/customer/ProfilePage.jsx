import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  AlertTriangle,
  Briefcase,
  CheckCircle2,
  Edit3,
  Eye,
  EyeOff,
  Heart,
  Home,
  KeyRound,
  Lock,
  MapPin,
  Navigation,
  Plus,
  ShoppingBag,
  Star,
  Trash2,
  User,
} from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import {
  changeCustomerPassword,
  createSavedAddress,
  deleteSavedAddress,
  getCustomerProfile,
  setDefaultSavedAddress,
  updateAccountInfo,
  updateSavedAddress,
} from '../../api/profileApi'
import { clearCsrfToken } from '../../api/csrfService'
import useAuth from '../../hooks/useAuth'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

const PHONE_REGEX = /^[6-9][0-9]{9}$/
const PIN_REGEX = /^[1-9][0-9]{5}$/

function getLabelIcon(label) {
  if (label === 'WORK') return Briefcase
  if (label === 'OTHER') return MapPin
  return Home
}

function createEmptyAddressForm(user) {
  return {
    label: 'HOME',
    recipientName: user?.fullName || '',
    phone: user?.phone || '',
    addressLine: '',
    landmark: '',
    city: '',
    pinCode: '',
    defaultAddress: false,
  }
}

function ProfilePage() {
  const navigate = useNavigate()
  const { user, updateUserSnapshot, restoreSession } = useAuth()
  const {
    location,
    hasLocation,
    savedAddresses,
    addressesLoading,
    hasIncompleteDefaultAddress,
    serviceableCount,
    locationNotice,
    clearLocationNotice,
    openSelector,
    selectSavedAddress,
    syncSavedAddresses,
  } = useDeliveryLocation()

  const [profileLoading, setProfileLoading] = useState(true)
  const [profileData, setProfileData] = useState(user)

  // Account Identity state
  const [accountForm, setAccountForm] = useState({
    fullName: user?.fullName || '',
    phone: user?.phone || '',
  })
  const [accountErrors, setAccountErrors] = useState({})
  const [accountSaving, setAccountSaving] = useState(false)
  const [accountAlert, setAccountAlert] = useState({ type: '', message: '' })

  // Saved Addresses UI state
  const [addressFormOpen, setAddressFormOpen] = useState(false)
  const [editingAddressId, setEditingAddressId] = useState(null)
  const [addressForm, setAddressForm] = useState(() => createEmptyAddressForm(user))
  const [addressErrors, setAddressErrors] = useState({})
  const [addressSaving, setAddressSaving] = useState(false)
  const [addressActionId, setAddressActionId] = useState(null)
  const [confirmDeleteId, setConfirmDeleteId] = useState(null)
  const [addressAlert, setAddressAlert] = useState({ type: '', message: '' })

  // Change Password state
  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  })
  const [showPasswords, setShowPasswords] = useState({
    current: false,
    next: false,
    confirm: false,
  })
  const [passwordErrors, setPasswordErrors] = useState({})
  const [passwordSaving, setPasswordSaving] = useState(false)
  const [passwordAlert, setPasswordAlert] = useState({ type: '', message: '' })

  const loadInitialProfile = useCallback(async () => {
    setProfileLoading(true)
    try {
      const response = await getCustomerProfile()
      if (response?.success && response.data) {
        setProfileData(response.data)
        setAccountForm({
          fullName: response.data.fullName || '',
          phone: response.data.phone || '',
        })
        updateUserSnapshot(response.data)
      }
      await syncSavedAddresses()
    } catch (err) {
      setAccountAlert({
        type: 'error',
        message: err.response?.data?.message || 'Unable to load your profile right now.',
      })
    } finally {
      setProfileLoading(false)
    }
  }, [syncSavedAddresses, updateUserSnapshot])

  useEffect(() => {
    loadInitialProfile()
  }, [loadInitialProfile])

  function validateAccountForm() {
    const errors = {}
    const cleanName = accountForm.fullName.trim()
    const cleanPhone = accountForm.phone.trim()

    if (!cleanName || cleanName.length < 2 || cleanName.length > 100) {
      errors.fullName = 'Full name must be between 2 and 100 characters.'
    }
    if (!PHONE_REGEX.test(cleanPhone)) {
      errors.phone = 'Enter a valid 10-digit Indian mobile number starting with 6–9.'
    }
    setAccountErrors(errors)
    return Object.keys(errors).length === 0
  }

  async function handleAccountSubmit(event) {
    event.preventDefault()
    if (accountSaving || !validateAccountForm()) return

    setAccountSaving(true)
    setAccountAlert({ type: '', message: '' })
    try {
      const response = await updateAccountInfo({
        fullName: accountForm.fullName.trim(),
        phone: accountForm.phone.trim(),
      })
      if (response?.success && response.data) {
        setProfileData(response.data)
        updateUserSnapshot(response.data)
        setAccountAlert({
          type: 'success',
          message: 'Account details updated successfully.',
        })
      }
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setAccountAlert({
        type: 'error',
        message: err.response?.data?.message || 'Unable to update account details.',
      })
    } finally {
      setAccountSaving(false)
    }
  }

  function openNewAddressForm() {
    setEditingAddressId(null)
    setAddressForm(createEmptyAddressForm(profileData || user))
    setAddressErrors({})
    setAddressAlert({ type: '', message: '' })
    setAddressFormOpen(true)
  }

  function openEditAddressForm(addr) {
    setEditingAddressId(addr.id)
    setAddressForm({
      label: addr.label || 'HOME',
      recipientName: addr.recipientName || '',
      phone: addr.phone || '',
      addressLine: addr.addressLine || '',
      landmark: addr.landmark || '',
      city: addr.city || '',
      pinCode: addr.pinCode || '',
      defaultAddress: Boolean(addr.defaultAddress),
    })
    setAddressErrors({})
    setAddressAlert({ type: '', message: '' })
    setAddressFormOpen(true)
  }

  function validateAddressForm() {
    const errors = {}
    const recipientName = addressForm.recipientName.trim()
    const phone = addressForm.phone.trim()
    const addressLine = addressForm.addressLine.trim()
    const landmark = addressForm.landmark.trim()
    const city = addressForm.city.trim()
    const pinCode = addressForm.pinCode.trim()

    if (!['HOME', 'WORK', 'OTHER'].includes(addressForm.label)) {
      errors.label = 'Choose HOME, WORK, or OTHER.'
    }
    if (recipientName.length < 2 || recipientName.length > 100) {
      errors.recipientName = 'Recipient name must be between 2 and 100 characters.'
    }
    if (!PHONE_REGEX.test(phone)) {
      errors.phone = 'Enter a valid 10-digit Indian mobile number.'
    }
    if (addressLine.length < 5 || addressLine.length > 500) {
      errors.addressLine = 'Address line must be between 5 and 500 characters.'
    }
    if (landmark.length > 150) {
      errors.landmark = 'Landmark cannot exceed 150 characters.'
    }
    if (city.length > 100) {
      errors.city = 'City cannot exceed 100 characters.'
    }
    if (!PIN_REGEX.test(pinCode)) {
      errors.pinCode = 'Enter a valid 6-digit Indian PIN code (e.g. 411004).'
    }

    setAddressErrors(errors)
    return Object.keys(errors).length === 0
  }

  async function handleAddressSubmit(event) {
    event.preventDefault()
    if (addressSaving || !validateAddressForm()) return

    const payload = {
      label: addressForm.label,
      recipientName: addressForm.recipientName.trim(),
      phone: addressForm.phone.trim(),
      addressLine: addressForm.addressLine.trim(),
      landmark: addressForm.landmark.trim() || null,
      city: addressForm.city.trim() || null,
      pinCode: addressForm.pinCode.trim(),
      defaultAddress: Boolean(addressForm.defaultAddress),
    }

    setAddressSaving(true)
    setAddressAlert({ type: '', message: '' })
    try {
      const response = editingAddressId
        ? await updateSavedAddress(editingAddressId, payload)
        : await createSavedAddress(payload)

      const savedAddr = response?.data || null
      await syncSavedAddresses({ editedAddress: editingAddressId ? savedAddr : null })

      const profileRes = await getCustomerProfile().catch(() => null)
      if (profileRes?.success && profileRes.data) {
        setProfileData(profileRes.data)
        updateUserSnapshot(profileRes.data)
      }

      setAddressFormOpen(false)
      setEditingAddressId(null)
      setAddressAlert({
        type: 'success',
        message: editingAddressId
          ? 'Saved address updated successfully.'
          : 'New delivery address added successfully.',
      })
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setAddressAlert({
        type: 'error',
        message: err.response?.data?.message || 'Unable to save delivery address.',
      })
    } finally {
      setAddressSaving(false)
    }
  }

  async function handleSetDefault(addressId) {
    if (addressActionId) return
    setAddressActionId(addressId)
    setAddressAlert({ type: '', message: '' })
    try {
      await setDefaultSavedAddress(addressId)
      await syncSavedAddresses()
      const profileRes = await getCustomerProfile().catch(() => null)
      if (profileRes?.success && profileRes.data) {
        setProfileData(profileRes.data)
        updateUserSnapshot(profileRes.data)
      }
      setAddressAlert({
        type: 'success',
        message: 'Default delivery address updated.',
      })
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setAddressAlert({
        type: 'error',
        message: err.response?.data?.message || 'Unable to set default delivery address.',
      })
    } finally {
      setAddressActionId(null)
    }
  }

  async function handleConfirmDelete(addressId) {
    if (addressActionId) return
    setAddressActionId(addressId)
    setAddressAlert({ type: '', message: '' })
    try {
      await deleteSavedAddress(addressId)
      setConfirmDeleteId(null)
      if (editingAddressId === addressId) {
        setAddressFormOpen(false)
        setEditingAddressId(null)
      }
      await syncSavedAddresses({ deletedAddressId: addressId })
      const profileRes = await getCustomerProfile().catch(() => null)
      if (profileRes?.success && profileRes.data) {
        setProfileData(profileRes.data)
        updateUserSnapshot(profileRes.data)
      }
      setAddressAlert({
        type: 'success',
        message: 'Saved address removed.',
      })
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setAddressAlert({
        type: 'error',
        message: err.response?.data?.message || 'Unable to delete saved address.',
      })
    } finally {
      setAddressActionId(null)
    }
  }

  async function handleUseForDelivery(addr) {
    setAddressAlert({ type: '', message: '' })
    const res = await selectSavedAddress(addr)
    if (!res.ok) {
      setAddressAlert({ type: 'error', message: res.error })
      return
    }
    if (res.count === 0) {
      setAddressAlert({
        type: 'warning',
        message: `Delivery PIN set to ${res.pinCode} (${addr.label}). Note: No open partner kitchens currently cover this PIN code.`,
      })
    } else {
      setAddressAlert({
        type: 'success',
        message: `Active delivery location updated to ${addr.label} · PIN ${res.pinCode} (${res.count} open restaurant(s) available).`,
      })
    }
  }

  function validatePasswordForm() {
    const errors = {}
    if (!passwordForm.currentPassword) {
      errors.currentPassword = 'Current password is required.'
    }
    if (passwordForm.newPassword.length < 8 || passwordForm.newPassword.length > 72) {
      errors.newPassword = 'New password must be between 8 and 72 characters.'
    }
    if (passwordForm.confirmPassword !== passwordForm.newPassword) {
      errors.confirmPassword = 'Passwords do not match.'
    }
    setPasswordErrors(errors)
    return Object.keys(errors).length === 0
  }

  async function handlePasswordSubmit(event) {
    event.preventDefault()
    if (passwordSaving || !validatePasswordForm()) return

    setPasswordSaving(true)
    setPasswordAlert({ type: '', message: '' })
    try {
      const response = await changeCustomerPassword({
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword,
      })
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
      setPasswordErrors({})
      clearCsrfToken()
      await restoreSession()
      navigate('/login', {
        replace: true,
        state: {
          successMessage:
            response?.message ||
            'Password updated successfully. Please sign in again with your new password.',
        },
      })
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setPasswordAlert({
        type: 'error',
        message: err.response?.data?.message || 'Unable to change password.',
      })
    } finally {
      setPasswordSaving(false)
    }
  }

  const displayName = profileData?.fullName || user?.fullName || 'QuickBite Customer'
  const initials = displayName
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0].toUpperCase())
    .join('')

  const incompleteCount = savedAddresses.filter((a) => !a.deliveryComplete).length

  return (
    <main className="qb-page qb-section">
      <div className="container">
        {/* Profile Hero Header */}
        <section className="qb-card mb-4">
          <div className="d-flex flex-wrap align-items-center justify-content-between gap-3">
            <div className="d-flex align-items-center gap-3">
              <div
                className="rounded-circle d-flex align-items-center justify-content-center fw-bold fs-4 text-white flex-shrink-0"
                style={{
                  width: '64px',
                  height: '64px',
                  background: 'linear-gradient(135deg, var(--qb-primary), var(--qb-primary-dark))',
                }}
                aria-hidden="true"
              >
                {initials || 'QB'}
              </div>
              <div>
                <p className="qb-text-primary fw-bold small mb-1">MY QUICKBITE ACCOUNT</p>
                <h1 className="h3 fw-bold mb-1">{displayName}</h1>
                <p className="small qb-text-muted mb-0">
                  {profileData?.email || user?.email} ·{' '}
                  <span className="badge text-bg-light border text-dark">CUSTOMER</span>
                </p>
              </div>
            </div>

            <div className="d-flex flex-wrap gap-2">
              <button
                type="button"
                className="btn btn-sm btn-warning fw-semibold d-inline-flex align-items-center gap-1"
                onClick={openSelector}
              >
                <MapPin size={15} aria-hidden="true" />
                <span>
                  {hasLocation
                    ? `Delivering to ${location.pinCode}`
                    : 'Set Delivery PIN'}
                </span>
              </button>
              <Link to="/cart" className="btn btn-sm btn-outline-dark d-inline-flex align-items-center gap-1">
                <ShoppingBag size={15} aria-hidden="true" />
                <span>Shopping Cart</span>
              </Link>
              <span
                className="btn btn-sm btn-outline-secondary disabled d-inline-flex align-items-center gap-1"
                title="Order history becomes active when transactional checkout launches"
              >
                <span>Orders (Soon)</span>
              </span>
              <span
                className="btn btn-sm btn-outline-secondary disabled d-inline-flex align-items-center gap-1"
                title="Saved favorite restaurants will unlock soon"
              >
                <Heart size={14} aria-hidden="true" />
                <span>Favorites (Soon)</span>
              </span>
            </div>
          </div>
        </section>

        {locationNotice && (
          <div
            className="alert alert-warning rounded-4 d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4"
            role="alert"
          >
            <div className="d-flex align-items-start gap-2 small">
              <AlertTriangle size={18} className="flex-shrink-0 mt-1" aria-hidden="true" />
              <span>{locationNotice}</span>
            </div>
            <div className="d-flex gap-2">
              <button
                type="button"
                className="btn btn-sm btn-warning fw-semibold"
                onClick={openSelector}
              >
                Choose Location
              </button>
              <button
                type="button"
                className="btn btn-sm btn-outline-dark"
                onClick={clearLocationNotice}
              >
                Dismiss
              </button>
            </div>
          </div>
        )}

        {profileLoading ? (
          <LoadingSpinner message="Loading your profile and saved addresses..." />
        ) : (
          <div className="row g-4 align-items-start">
            {/* Left Column: Account Details & Security */}
            <div className="col-12 col-lg-5 d-flex flex-column gap-4">
              {/* Account Identity Card */}
              <section className="qb-card" aria-labelledby="accountDetailsHeading">
                <div className="d-flex align-items-center gap-2 mb-3">
                  <User size={19} className="qb-text-primary" aria-hidden="true" />
                  <h2 id="accountDetailsHeading" className="h5 fw-bold mb-0">
                    Account Details
                  </h2>
                </div>

                <AlertMessage
                  type={accountAlert.type || 'info'}
                  message={accountAlert.message}
                  onClose={() => setAccountAlert({ type: '', message: '' })}
                />

                <form onSubmit={handleAccountSubmit} noValidate>
                  <div className="mb-3">
                    <label htmlFor="profileEmail" className="qb-label">
                      Registered Email
                    </label>
                    <div className="input-group">
                      <input
                        id="profileEmail"
                        type="email"
                        className="form-control bg-light"
                        value={profileData?.email || user?.email || ''}
                        readOnly
                        disabled
                      />
                      <span className="input-group-text bg-light text-muted" title="Read-only account identifier">
                        <Lock size={15} aria-hidden="true" />
                      </span>
                    </div>
                    <div className="form-text">
                      Registered email is locked for account security.
                    </div>
                  </div>

                  <div className="mb-3">
                    <label htmlFor="profileFullName" className="qb-label">
                      Full Name <span className="text-danger">*</span>
                    </label>
                    <input
                      id="profileFullName"
                      type="text"
                      maxLength={100}
                      className={`qb-input ${accountErrors.fullName ? 'is-invalid' : ''}`}
                      value={accountForm.fullName}
                      onChange={(e) => {
                        setAccountForm((prev) => ({ ...prev, fullName: e.target.value }))
                        setAccountErrors((prev) => ({ ...prev, fullName: '' }))
                      }}
                      disabled={accountSaving}
                    />
                    {accountErrors.fullName && (
                      <div className="text-danger small mt-1">{accountErrors.fullName}</div>
                    )}
                  </div>

                  <div className="mb-3">
                    <label htmlFor="profilePhone" className="qb-label">
                      Mobile Number <span className="text-danger">*</span>
                    </label>
                    <input
                      id="profilePhone"
                      type="tel"
                      inputMode="numeric"
                      maxLength={10}
                      className={`qb-input ${accountErrors.phone ? 'is-invalid' : ''}`}
                      value={accountForm.phone}
                      onChange={(e) => {
                        setAccountForm((prev) => ({ ...prev, phone: e.target.value }))
                        setAccountErrors((prev) => ({ ...prev, phone: '' }))
                      }}
                      disabled={accountSaving}
                    />
                    {accountErrors.phone && (
                      <div className="text-danger small mt-1">{accountErrors.phone}</div>
                    )}
                  </div>

                  <Button type="submit" loading={accountSaving} className="w-100">
                    {accountSaving ? 'Saving Profile...' : 'Save Account Details'}
                  </Button>
                </form>
              </section>

              {/* Change Password Card */}
              <section className="qb-card" aria-labelledby="securityPasswordHeading">
                <div className="d-flex align-items-center gap-2 mb-3">
                  <KeyRound size={19} className="qb-text-primary" aria-hidden="true" />
                  <h2 id="securityPasswordHeading" className="h5 fw-bold mb-0">
                    Change Password
                  </h2>
                </div>

                <AlertMessage
                  type={passwordAlert.type || 'info'}
                  message={passwordAlert.message}
                  onClose={() => setPasswordAlert({ type: '', message: '' })}
                />

                <form onSubmit={handlePasswordSubmit} noValidate>
                  <div className="mb-3">
                    <label htmlFor="currentPasswordInput" className="qb-label">
                      Current Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="currentPasswordInput"
                        type={showPasswords.current ? 'text' : 'password'}
                        className="form-control"
                        value={passwordForm.currentPassword}
                        onChange={(e) => {
                          setPasswordForm((prev) => ({ ...prev, currentPassword: e.target.value }))
                          setPasswordErrors((prev) => ({ ...prev, currentPassword: '' }))
                        }}
                        disabled={passwordSaving}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary"
                        aria-label={showPasswords.current ? 'Hide current password' : 'Show current password'}
                        onClick={() =>
                          setShowPasswords((prev) => ({ ...prev, current: !prev.current }))
                        }
                      >
                        {showPasswords.current ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                    {passwordErrors.currentPassword && (
                      <div className="text-danger small mt-1">{passwordErrors.currentPassword}</div>
                    )}
                  </div>

                  <div className="mb-3">
                    <label htmlFor="newPasswordInput" className="qb-label">
                      New Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="newPasswordInput"
                        type={showPasswords.next ? 'text' : 'password'}
                        className="form-control"
                        value={passwordForm.newPassword}
                        onChange={(e) => {
                          setPasswordForm((prev) => ({ ...prev, newPassword: e.target.value }))
                          setPasswordErrors((prev) => ({ ...prev, newPassword: '' }))
                        }}
                        disabled={passwordSaving}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary"
                        aria-label={showPasswords.next ? 'Hide new password' : 'Show new password'}
                        onClick={() =>
                          setShowPasswords((prev) => ({ ...prev, next: !prev.next }))
                        }
                      >
                        {showPasswords.next ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                    <div className="form-text">Use at least 8 characters.</div>
                    {passwordErrors.newPassword && (
                      <div className="text-danger small mt-1">{passwordErrors.newPassword}</div>
                    )}
                  </div>

                  <div className="mb-3">
                    <label htmlFor="confirmNewPasswordInput" className="qb-label">
                      Confirm New Password <span className="text-danger">*</span>
                    </label>
                    <div className="input-group">
                      <input
                        id="confirmNewPasswordInput"
                        type={showPasswords.confirm ? 'text' : 'password'}
                        className="form-control"
                        value={passwordForm.confirmPassword}
                        onChange={(e) => {
                          setPasswordForm((prev) => ({ ...prev, confirmPassword: e.target.value }))
                          setPasswordErrors((prev) => ({ ...prev, confirmPassword: '' }))
                        }}
                        disabled={passwordSaving}
                      />
                      <button
                        type="button"
                        className="btn btn-outline-secondary"
                        aria-label={
                          showPasswords.confirm
                            ? 'Hide password confirmation'
                            : 'Show password confirmation'
                        }
                        onClick={() =>
                          setShowPasswords((prev) => ({ ...prev, confirm: !prev.confirm }))
                        }
                      >
                        {showPasswords.confirm ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                    {passwordErrors.confirmPassword && (
                      <div className="text-danger small mt-1">{passwordErrors.confirmPassword}</div>
                    )}
                  </div>

                  <Button type="submit" variant="outline" loading={passwordSaving} className="w-100">
                    {passwordSaving ? 'Updating Password...' : 'Update Password'}
                  </Button>
                </form>
              </section>
            </div>

            {/* Right Column: Saved Delivery Addresses */}
            <div className="col-12 col-lg-7">
              <section className="qb-card" aria-labelledby="savedAddressesHeading">
                <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                  <div>
                    <h2 id="savedAddressesHeading" className="h5 fw-bold mb-1">
                      Saved Delivery Addresses ({savedAddresses.length})
                    </h2>
                    <p className="small qb-text-muted mb-0">
                      Manage HOME, WORK, and OTHER addresses. Setting a delivery address here
                      keeps your cart PIN serviceability synchronized.
                    </p>
                  </div>

                  {!addressFormOpen && (
                    <button
                      type="button"
                      className="btn btn-warning btn-sm fw-semibold d-inline-flex align-items-center gap-1"
                      onClick={openNewAddressForm}
                    >
                      <Plus size={16} aria-hidden="true" />
                      <span>Add New Address</span>
                    </button>
                  )}
                </div>

                {(hasIncompleteDefaultAddress || incompleteCount > 0) && (
                  <div className="alert alert-warning small d-flex align-items-start gap-2 mb-3" role="status">
                    <AlertTriangle size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                    <span>
                      <strong>Complete your address to use it for delivery.</strong> Legacy addresses
                      missing a 6-digit PIN cannot be selected for ordering or set as default until
                      updated via <em>Edit</em>.
                    </span>
                  </div>
                )}

                <AlertMessage
                  type={addressAlert.type || 'info'}
                  message={addressAlert.message}
                  onClose={() => setAddressAlert({ type: '', message: '' })}
                />

                {addressFormOpen && (
                  <form
                    onSubmit={handleAddressSubmit}
                    noValidate
                    className="border rounded-4 bg-light p-3 p-md-4 mb-4"
                    aria-label={editingAddressId ? 'Edit saved address' : 'Add saved address'}
                  >
                    <h3 className="h6 fw-bold mb-3">
                      {editingAddressId ? 'Edit Delivery Address' : 'Add New Delivery Address'}
                    </h3>

                    <div className="row g-3">
                      <div className="col-12 col-sm-4">
                        <label htmlFor="addrLabel" className="qb-label">
                          Label <span className="text-danger">*</span>
                        </label>
                        <select
                          id="addrLabel"
                          className="form-select"
                          value={addressForm.label}
                          onChange={(e) =>
                            setAddressForm((prev) => ({ ...prev, label: e.target.value }))
                          }
                          disabled={addressSaving}
                        >
                          <option value="HOME">HOME</option>
                          <option value="WORK">WORK</option>
                          <option value="OTHER">OTHER</option>
                        </select>
                        {addressErrors.label && (
                          <div className="text-danger small mt-1">{addressErrors.label}</div>
                        )}
                      </div>

                      <div className="col-12 col-sm-4">
                        <label htmlFor="addrRecipient" className="qb-label">
                          Recipient Name <span className="text-danger">*</span>
                        </label>
                        <input
                          id="addrRecipient"
                          type="text"
                          maxLength={100}
                          className="form-control"
                          value={addressForm.recipientName}
                          onChange={(e) => {
                            setAddressForm((prev) => ({ ...prev, recipientName: e.target.value }))
                            setAddressErrors((prev) => ({ ...prev, recipientName: '' }))
                          }}
                          disabled={addressSaving}
                        />
                        {addressErrors.recipientName && (
                          <div className="text-danger small mt-1">{addressErrors.recipientName}</div>
                        )}
                      </div>

                      <div className="col-12 col-sm-4">
                        <label htmlFor="addrPhone" className="qb-label">
                          Phone Number <span className="text-danger">*</span>
                        </label>
                        <input
                          id="addrPhone"
                          type="tel"
                          inputMode="numeric"
                          maxLength={10}
                          className="form-control"
                          value={addressForm.phone}
                          onChange={(e) => {
                            setAddressForm((prev) => ({ ...prev, phone: e.target.value }))
                            setAddressErrors((prev) => ({ ...prev, phone: '' }))
                          }}
                          disabled={addressSaving}
                        />
                        {addressErrors.phone && (
                          <div className="text-danger small mt-1">{addressErrors.phone}</div>
                        )}
                      </div>

                      <div className="col-12">
                        <label htmlFor="addrLine" className="qb-label">
                          Flat / Street Address <span className="text-danger">*</span>
                        </label>
                        <input
                          id="addrLine"
                          type="text"
                          maxLength={500}
                          className="form-control"
                          placeholder="e.g. Flat 302, Green Park Apts, FC Road"
                          value={addressForm.addressLine}
                          onChange={(e) => {
                            setAddressForm((prev) => ({ ...prev, addressLine: e.target.value }))
                            setAddressErrors((prev) => ({ ...prev, addressLine: '' }))
                          }}
                          disabled={addressSaving}
                        />
                        {addressErrors.addressLine && (
                          <div className="text-danger small mt-1">{addressErrors.addressLine}</div>
                        )}
                      </div>

                      <div className="col-12 col-sm-4">
                        <label htmlFor="addrLandmark" className="qb-label">
                          Landmark (Optional)
                        </label>
                        <input
                          id="addrLandmark"
                          type="text"
                          maxLength={150}
                          className="form-control"
                          placeholder="Near Goodluck Chowk"
                          value={addressForm.landmark}
                          onChange={(e) =>
                            setAddressForm((prev) => ({ ...prev, landmark: e.target.value }))
                          }
                          disabled={addressSaving}
                        />
                        {addressErrors.landmark && (
                          <div className="text-danger small mt-1">{addressErrors.landmark}</div>
                        )}
                      </div>

                      <div className="col-12 col-sm-4">
                        <label htmlFor="addrCity" className="qb-label">
                          City (Optional)
                        </label>
                        <input
                          id="addrCity"
                          type="text"
                          maxLength={100}
                          className="form-control"
                          placeholder="e.g. Pune"
                          value={addressForm.city}
                          onChange={(e) =>
                            setAddressForm((prev) => ({ ...prev, city: e.target.value }))
                          }
                          disabled={addressSaving}
                        />
                        {addressErrors.city && (
                          <div className="text-danger small mt-1">{addressErrors.city}</div>
                        )}
                      </div>

                      <div className="col-12 col-sm-4">
                        <label htmlFor="addrPinCode" className="qb-label">
                          6-Digit PIN Code <span className="text-danger">*</span>
                        </label>
                        <input
                          id="addrPinCode"
                          type="text"
                          inputMode="numeric"
                          maxLength={6}
                          className="form-control"
                          placeholder="e.g. 411004"
                          value={addressForm.pinCode}
                          onChange={(e) => {
                            setAddressForm((prev) => ({ ...prev, pinCode: e.target.value }))
                            setAddressErrors((prev) => ({ ...prev, pinCode: '' }))
                          }}
                          disabled={addressSaving}
                        />
                        {addressErrors.pinCode && (
                          <div className="text-danger small mt-1">{addressErrors.pinCode}</div>
                        )}
                      </div>

                      <div className="col-12">
                        <div className="form-check">
                          <input
                            id="addrDefaultCheck"
                            type="checkbox"
                            className="form-check-input"
                            checked={addressForm.defaultAddress}
                            onChange={(e) =>
                              setAddressForm((prev) => ({
                                ...prev,
                                defaultAddress: e.target.checked,
                              }))
                            }
                            disabled={addressSaving}
                          />
                          <label htmlFor="addrDefaultCheck" className="form-check-label small fw-semibold">
                            Make this my default delivery address
                          </label>
                        </div>
                      </div>
                    </div>

                    <div className="d-flex flex-wrap gap-2 mt-3">
                      <Button type="submit" loading={addressSaving}>
                        {addressSaving
                          ? 'Saving Address...'
                          : editingAddressId
                            ? 'Save Changes'
                            : 'Save Address'}
                      </Button>
                      <button
                        type="button"
                        className="btn btn-outline-secondary"
                        disabled={addressSaving}
                        onClick={() => {
                          setAddressFormOpen(false)
                          setEditingAddressId(null)
                          setAddressErrors({})
                        }}
                      >
                        Cancel
                      </button>
                    </div>
                  </form>
                )}

                {addressesLoading ? (
                  <p className="small qb-text-muted mb-0">Refreshing saved addresses...</p>
                ) : savedAddresses.length === 0 ? (
                  <div className="border rounded-4 p-4 text-center bg-light">
                    <MapPin size={28} className="qb-text-primary mb-2" aria-hidden="true" />
                    <h3 className="h6 fw-bold mb-1">No saved delivery addresses yet</h3>
                    <p className="small qb-text-muted mb-3">
                      Save your Home, Work, or frequent delivery locations for quick one-click PIN switching.
                    </p>
                    {!addressFormOpen && (
                      <button
                        type="button"
                        className="btn btn-sm btn-warning fw-semibold"
                        onClick={openNewAddressForm}
                      >
                        Add First Address
                      </button>
                    )}
                  </div>
                ) : (
                  <div className="row row-cols-1 row-cols-md-2 g-3">
                    {savedAddresses.map((addr) => {
                      const LabelIcon = getLabelIcon(addr.label)
                      const isActiveDelivery =
                        location?.source === 'SAVED_ADDRESS' && location?.addressId === addr.id
                      const busy = addressActionId === addr.id

                      return (
                        <div className="col" key={addr.id}>
                          <article
                            className={`border rounded-4 p-3 h-100 d-flex flex-column justify-content-between ${
                              isActiveDelivery
                                ? 'border-warning bg-warning-subtle'
                                : addr.deliveryComplete
                                  ? 'bg-white'
                                  : 'border-danger-subtle bg-light'
                            }`}
                          >
                            <div>
                              <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <div className="d-flex align-items-center gap-2 flex-wrap">
                                  <LabelIcon
                                    size={16}
                                    className="qb-text-primary flex-shrink-0"
                                    aria-hidden="true"
                                  />
                                  <span className="fw-bold small">{addr.label}</span>
                                  {addr.defaultAddress && (
                                    <span className="badge text-bg-warning">Default</span>
                                  )}
                                  {isActiveDelivery && (
                                    <span className="badge text-bg-dark">Active Location</span>
                                  )}
                                </div>

                                {addr.deliveryComplete ? (
                                  <span className="badge text-bg-success d-inline-flex align-items-center gap-1">
                                    <CheckCircle2 size={12} aria-hidden="true" />
                                    <span>PIN {addr.pinCode}</span>
                                  </span>
                                ) : (
                                  <span className="badge text-bg-danger">Missing PIN</span>
                                )}
                              </div>

                              <p className="fw-semibold small mb-1">{addr.recipientName}</p>
                              <p className="small qb-text-muted mb-1">{addr.addressLine}</p>
                              {(addr.landmark || addr.city) && (
                                <p className="small qb-text-muted mb-1">
                                  {[addr.landmark, addr.city].filter(Boolean).join(' · ')}
                                </p>
                              )}
                              <p className="small qb-text-muted mb-2">Phone: {addr.phone}</p>

                              {!addr.deliveryComplete && (
                                <p className="small text-danger fw-semibold mb-2">
                                  Complete your address to use it for delivery.
                                </p>
                              )}

                              {isActiveDelivery && serviceableCount === 0 && (
                                <p className="small text-warning-emphasis mb-2">
                                  Valid address, but no open kitchens currently serve PIN {addr.pinCode}.
                                </p>
                              )}
                            </div>

                            <div className="pt-2 border-top">
                              {confirmDeleteId === addr.id ? (
                                <div className="d-flex flex-wrap align-items-center justify-content-between gap-2">
                                  <span className="small text-danger fw-semibold">
                                    Delete this address?
                                  </span>
                                  <div className="d-flex gap-2">
                                    <button
                                      type="button"
                                      className="btn btn-sm btn-danger"
                                      disabled={busy}
                                      onClick={() => handleConfirmDelete(addr.id)}
                                    >
                                      {busy ? 'Deleting...' : 'Confirm'}
                                    </button>
                                    <button
                                      type="button"
                                      className="btn btn-sm btn-outline-secondary"
                                      disabled={busy}
                                      onClick={() => setConfirmDeleteId(null)}
                                    >
                                      Cancel
                                    </button>
                                  </div>
                                </div>
                              ) : (
                                <div className="d-flex flex-wrap gap-2">
                                  {addr.deliveryComplete && !isActiveDelivery && (
                                    <button
                                      type="button"
                                      className="btn btn-sm btn-warning fw-semibold d-inline-flex align-items-center gap-1"
                                      disabled={busy}
                                      onClick={() => handleUseForDelivery(addr)}
                                    >
                                      <Navigation size={13} aria-hidden="true" />
                                      <span>Use</span>
                                    </button>
                                  )}

                                  {!addr.defaultAddress && (
                                    <button
                                      type="button"
                                      className="btn btn-sm btn-outline-dark d-inline-flex align-items-center gap-1"
                                      disabled={busy || !addr.deliveryComplete}
                                      title={
                                        addr.deliveryComplete
                                          ? 'Make default delivery address'
                                          : 'Add a 6-digit PIN first'
                                      }
                                      onClick={() => handleSetDefault(addr.id)}
                                    >
                                      <Star size={13} aria-hidden="true" />
                                      <span>Set Default</span>
                                    </button>
                                  )}

                                  <button
                                    type="button"
                                    className="btn btn-sm btn-outline-secondary d-inline-flex align-items-center gap-1"
                                    disabled={busy}
                                    onClick={() => openEditAddressForm(addr)}
                                  >
                                    <Edit3 size={13} aria-hidden="true" />
                                    <span>Edit</span>
                                  </button>

                                  <button
                                    type="button"
                                    className="btn btn-sm btn-outline-danger d-inline-flex align-items-center gap-1 ms-auto"
                                    disabled={busy}
                                    onClick={() => setConfirmDeleteId(addr.id)}
                                    aria-label={`Delete ${addr.label} address`}
                                  >
                                    <Trash2 size={13} aria-hidden="true" />
                                  </button>
                                </div>
                              )}
                            </div>
                          </article>
                        </div>
                      )
                    })}
                  </div>
                )}
              </section>
            </div>
          </div>
        )}
      </div>
    </main>
  )
}

export default ProfilePage
