import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import {
  getOwnerRestaurant,
  onboardOwnerRestaurant,
  updateOwnerRestaurant,
  updateOwnerRestaurantStatus,
} from '../../api/restaurantApi'
import { clearCsrfToken } from '../../api/csrfService'
import useAuth from '../../hooks/useAuth'

const emptyForm = {
  name: '',
  description: '',
  cuisineType: '',
  address: '',
  city: '',
  pinCode: '',
  phone: '',
  deliveryFee: '0.00',
}

const phonePattern = /^[+0-9()\- ]{7,20}$/
const pinPattern = /^[1-9][0-9]{5}$/

function getApprovalBadge(status) {
  if (status === 'APPROVED') return 'text-bg-success'
  if (status === 'REJECTED') return 'text-bg-danger'
  return 'text-bg-warning'
}

function OwnerDashboardPage() {
  const { user } = useAuth()

  const [restaurant, setRestaurant] = useState(null)
  const [hasRestaurant, setHasRestaurant] = useState(false)
  const [formData, setFormData] = useState(emptyForm)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [toggling, setToggling] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  useEffect(() => {
    let active = true

    async function loadOwnerRestaurant() {
      setLoading(true)
      setError('')

      try {
        const response = await getOwnerRestaurant()

        if (!response?.success || !response?.data) {
          throw new Error('Unable to verify restaurant details.')
        }

        if (active) {
          const data = response.data
          setRestaurant(data)
          setHasRestaurant(true)
          setFormData({
            name: data.name ?? '',
            description: data.description ?? '',
            cuisineType: data.cuisineType ?? '',
            address: data.address ?? '',
            city: data.city ?? '',
            pinCode: data.pinCode ?? '',
            phone: data.phone ?? '',
            deliveryFee:
              data.deliveryFee !== null && data.deliveryFee !== undefined
                ? String(data.deliveryFee)
                : '0.00',
          })
        }
      } catch (err) {
        if (!active) return

        if (err.response?.status === 404) {
          setRestaurant(null)
          setHasRestaurant(false)
          setFormData(emptyForm)
        } else {
          setError(
            err.response?.data?.message ||
              err.message ||
              'Unable to load your restaurant.'
          )
        }
      } finally {
        if (active) {
          setLoading(false)
        }
      }
    }

    loadOwnerRestaurant()

    return () => {
      active = false
    }
  }, [refreshCount])

  function handleChange(event) {
    const { name, value } = event.target

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }))

    setError('')
    setSuccess('')
  }

  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting) return

    const feeValue = Number(formData.deliveryFee)

    const payload = {
      name: formData.name.trim(),
      description: formData.description.trim(),
      cuisineType: formData.cuisineType.trim(),
      address: formData.address.trim(),
      city: formData.city.trim(),
      pinCode: formData.pinCode.trim(),
      phone: formData.phone.trim(),
      deliveryFee: Number.isFinite(feeValue) ? feeValue : -1,
    }

    if (
      !payload.name ||
      !payload.cuisineType ||
      !payload.address ||
      !payload.city ||
      !payload.pinCode ||
      !payload.phone
    ) {
      setError('Please complete all required restaurant fields.')
      return
    }

    if (!pinPattern.test(payload.pinCode)) {
      setError('Enter a valid 6-digit Indian PIN code.')
      return
    }

    if (!phonePattern.test(payload.phone)) {
      setError('Enter a valid restaurant contact number.')
      return
    }

    if (payload.deliveryFee < 0) {
      setError('Delivery fee must be 0.00 or greater.')
      return
    }

    setSubmitting(true)
    setError('')
    setSuccess('')

    try {
      const response = hasRestaurant
        ? await updateOwnerRestaurant(payload)
        : await onboardOwnerRestaurant(payload)

      if (!response?.success || !response?.data) {
        throw new Error('Unable to verify saved restaurant details.')
      }

      setRestaurant(response.data)
      setHasRestaurant(true)
      setSuccess(
        hasRestaurant
          ? 'Restaurant profile updated successfully.'
          : 'Restaurant submitted for administrator approval.'
      )
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
        setError(
          'Security token expired or access denied. Please try again.'
        )
      } else {
        setError(
          err.response?.data?.message ||
            err.message ||
            'Unable to save restaurant details.'
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  async function handleToggleOpen() {
    if (!restaurant || toggling) return

    setToggling(true)
    setError('')
    setSuccess('')

    try {
      const response = await updateOwnerRestaurantStatus(!restaurant.open)

      if (!response?.success || !response?.data) {
        throw new Error('Unable to update opening status.')
      }

      setRestaurant(response.data)
      setSuccess(
        `${response.data.name} is now ${
          response.data.open ? 'Open' : 'Closed'
        }.`
      )
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
        setError('Security token expired or access denied. Please try again.')
      } else {
        setError(
          err.response?.data?.message ||
            err.message ||
            'Unable to update restaurant status.'
        )
      }
    } finally {
      setToggling(false)
    }
  }

  if (loading) {
    return (
      <LoadingSpinner
        message="Loading owner dashboard..."
        fullPage
      />
    )
  }

  const canToggleOpen =
    restaurant &&
    restaurant.active === true &&
    restaurant.approvalStatus === 'APPROVED'

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">
              QUICKBITE PARTNER PORTAL
            </p>
            <h1 className="h2 mb-1">
              Restaurant Owner Dashboard
            </h1>
            <p className="qb-text-muted mb-0">
              Welcome, {user?.fullName}. Manage your restaurant onboarding and profile.
            </p>
          </div>

          <div className="d-flex flex-wrap gap-2">
            <Link
              to="/restaurants"
              className="qb-btn qb-btn-outline"
            >
              Browse Marketplace
            </Link>
            {restaurant?.id &&
              restaurant.approvalStatus === 'APPROVED' &&
              restaurant.active === true && (
                <Link
                  to={`/restaurants/${restaurant.id}`}
                  className="qb-btn qb-btn-primary"
                >
                  View Public Page
                </Link>
              )}
          </div>
        </div>

        <AlertMessage
          type="success"
          message={success}
          onClose={() => setSuccess('')}
        />

        <AlertMessage
          type="error"
          message={error}
          onClose={() => setError('')}
        />

        {hasRestaurant && restaurant && (
          <section className="qb-card mb-4">
            <div className="d-flex flex-wrap justify-content-between align-items-start gap-3">
              <div>
                <div className="d-flex flex-wrap align-items-center gap-2 mb-2">
                  <h2 className="h4 mb-0">{restaurant.name}</h2>

                  <span
                    className={`badge rounded-pill ${getApprovalBadge(
                      restaurant.approvalStatus
                    )}`}
                  >
                    {restaurant.approvalStatus}
                  </span>

                  <span
                    className={`badge rounded-pill ${
                      restaurant.active
                        ? 'text-bg-success'
                        : 'text-bg-danger'
                    }`}
                  >
                    {restaurant.active ? 'Active' : 'Suspended'}
                  </span>

                  <span
                    className={`badge rounded-pill ${
                      restaurant.open
                        ? 'text-bg-success'
                        : 'text-bg-secondary'
                    }`}
                  >
                    {restaurant.open ? 'Open' : 'Closed'}
                  </span>
                </div>

                <p className="qb-text-muted mb-1">
                  <strong>Cuisine:</strong> {restaurant.cuisineType} ·{' '}
                  <strong>City:</strong> {restaurant.city} ({restaurant.pinCode || 'No PIN'})
                </p>

                <p className="qb-text-muted mb-0">
                  <strong>Delivery Fee:</strong>{' '}
                  {Number(restaurant.deliveryFee) > 0
                    ? `₹${Number(restaurant.deliveryFee).toFixed(2)}`
                    : 'Free Delivery'}
                </p>
              </div>

              <div className="d-flex flex-wrap gap-2">
                <Button
                  variant={restaurant.open ? 'outline' : 'primary'}
                  disabled={!canToggleOpen || toggling}
                  loading={toggling}
                  onClick={handleToggleOpen}
                >
                  {restaurant.open ? 'Close Restaurant' : 'Open Restaurant'}
                </Button>

                <Button
                  variant="outline"
                  onClick={() => setRefreshCount((c) => c + 1)}
                >
                  Refresh Status
                </Button>
              </div>
            </div>

            {restaurant.approvalStatus === 'PENDING' && (
              <div className="alert alert-warning mt-3 mb-0" role="status">
                Your restaurant is pending administrator approval. It will appear publicly once approved.
              </div>
            )}

            {restaurant.approvalStatus === 'REJECTED' && (
              <div className="alert alert-danger mt-3 mb-0" role="alert">
                <strong>Onboarding rejected:</strong>{' '}
                {restaurant.rejectionReason || 'Please update your details and resubmit.'}
                <div className="small mt-1">
                  Saving updated restaurant details below will resubmit your application for review.
                </div>
              </div>
            )}

            {restaurant.active === false && (
              <div className="alert alert-danger mt-3 mb-0" role="alert">
                <strong>Restaurant suspended:</strong>{' '}
                {restaurant.suspendedReason || 'Contact QuickBite support for assistance.'}
              </div>
            )}
          </section>
        )}

        <section className="qb-card">
          <h2 className="h4 mb-2">
            {hasRestaurant
              ? 'Update Restaurant Profile'
              : 'Onboard Your Restaurant'}
          </h2>
          <p className="qb-text-muted mb-4">
            {hasRestaurant
              ? 'Keep your restaurant contact, PIN code, and delivery fee up to date.'
              : 'Submit your restaurant details to join QuickBite. New listings require administrator approval.'}
          </p>

          <form onSubmit={handleSubmit} noValidate>
            <div className="row g-3">
              <div className="col-12 col-md-6">
                <label htmlFor="ownerRestName" className="qb-label">
                  Restaurant Name *
                </label>
                <input
                  id="ownerRestName"
                  name="name"
                  type="text"
                  className="qb-input"
                  value={formData.name}
                  onChange={handleChange}
                  maxLength={150}
                  required
                  disabled={submitting || restaurant?.active === false}
                  placeholder="e.g. Spice Courtyard"
                />
              </div>

              <div className="col-12 col-md-6">
                <label htmlFor="ownerRestCuisine" className="qb-label">
                  Cuisine Type *
                </label>
                <input
                  id="ownerRestCuisine"
                  name="cuisineType"
                  type="text"
                  className="qb-input"
                  value={formData.cuisineType}
                  onChange={handleChange}
                  maxLength={100}
                  required
                  disabled={submitting || restaurant?.active === false}
                  placeholder="e.g. North Indian, South Indian"
                />
              </div>

              <div className="col-12">
                <label htmlFor="ownerRestDescription" className="qb-label">
                  Description
                </label>
                <textarea
                  id="ownerRestDescription"
                  name="description"
                  className="qb-input"
                  rows={3}
                  value={formData.description}
                  onChange={handleChange}
                  maxLength={1000}
                  disabled={submitting || restaurant?.active === false}
                  placeholder="Tell customers about your kitchen and signature dishes"
                />
              </div>

              <div className="col-12">
                <label htmlFor="ownerRestAddress" className="qb-label">
                  Street Address *
                </label>
                <input
                  id="ownerRestAddress"
                  name="address"
                  type="text"
                  className="qb-input"
                  value={formData.address}
                  onChange={handleChange}
                  maxLength={500}
                  required
                  disabled={submitting || restaurant?.active === false}
                  placeholder="Shop/Plot, Street, Landmark"
                />
              </div>

              <div className="col-12 col-md-4">
                <label htmlFor="ownerRestCity" className="qb-label">
                  City *
                </label>
                <input
                  id="ownerRestCity"
                  name="city"
                  type="text"
                  className="qb-input"
                  value={formData.city}
                  onChange={handleChange}
                  maxLength={100}
                  required
                  disabled={submitting || restaurant?.active === false}
                  placeholder="e.g. Pune"
                />
              </div>

              <div className="col-12 col-md-4">
                <label htmlFor="ownerRestPin" className="qb-label">
                  PIN Code *
                </label>
                <input
                  id="ownerRestPin"
                  name="pinCode"
                  type="text"
                  inputMode="numeric"
                  className="qb-input"
                  value={formData.pinCode}
                  onChange={handleChange}
                  maxLength={6}
                  required
                  disabled={submitting || restaurant?.active === false}
                  placeholder="e.g. 411001"
                />
              </div>

              <div className="col-12 col-md-4">
                <label htmlFor="ownerRestPhone" className="qb-label">
                  Contact Number *
                </label>
                <input
                  id="ownerRestPhone"
                  name="phone"
                  type="tel"
                  className="qb-input"
                  value={formData.phone}
                  onChange={handleChange}
                  maxLength={20}
                  required
                  disabled={submitting || restaurant?.active === false}
                  placeholder="e.g. 9876543210"
                />
              </div>

              <div className="col-12 col-md-4">
                <label htmlFor="ownerRestFee" className="qb-label">
                  Delivery Fee (₹) *
                </label>
                <input
                  id="ownerRestFee"
                  name="deliveryFee"
                  type="number"
                  step="0.01"
                  min="0"
                  className="qb-input"
                  value={formData.deliveryFee}
                  onChange={handleChange}
                  required
                  disabled={submitting || restaurant?.active === false}
                />
              </div>
            </div>

            <div className="mt-4">
              <Button
                type="submit"
                loading={submitting}
                disabled={restaurant?.active === false}
              >
                {hasRestaurant
                  ? 'Save Restaurant Profile'
                  : 'Submit for Approval'}
              </Button>
            </div>
          </form>
        </section>
      </div>
    </main>
  )
}

export default OwnerDashboardPage
