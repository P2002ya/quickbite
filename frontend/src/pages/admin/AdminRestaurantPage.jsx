import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import {
  getAdminRestaurants,
  updateRestaurantStatus,
  approveRestaurant,
  rejectRestaurant,
  updateRestaurantSuspension,
} from '../../api/restaurantApi'

import { clearCsrfToken } from '../../api/csrfService'

function getApprovalBadgeClass(status) {
  if (status === 'APPROVED') return 'text-bg-success'
  if (status === 'REJECTED') return 'text-bg-danger'
  return 'text-bg-warning'
}

function AdminRestaurantPage() {
  const [restaurants, setRestaurants] = useState([])
  const [approvalFilter, setApprovalFilter] = useState('ALL')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [updatingId, setUpdatingId] = useState(null)
  const [rejectingId, setRejectingId] = useState(null)
  const [rejectReason, setRejectReason] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  // Load all restaurants, including closed, pending, rejected, and suspended.
  useEffect(() => {
    let active = true

    async function loadRestaurants() {
      setLoading(true)
      setError('')

      try {
        const response = await getAdminRestaurants()

        if (
          !response?.success ||
          !Array.isArray(response.data)
        ) {
          throw new Error('Invalid restaurant response.')
        }

        if (active) {
          setRestaurants(response.data)
        }
      } catch (err) {
        if (active) {
          setRestaurants([])

          setError(
            err.response?.data?.message ||
            err.message ||
            'Unable to load restaurants.'
          )
        }
      } finally {
        if (active) {
          setLoading(false)
        }
      }
    }

    loadRestaurants()

    return () => {
      active = false
    }
  }, [refreshCount])

  async function runRestaurantAction(id, actionFn, successMessage) {
    if (updatingId !== null) return

    setUpdatingId(id)
    setError('')
    setSuccess('')

    try {
      const response = await actionFn()

      if (!response?.success) {
        throw new Error('Unable to complete restaurant action.')
      }

      setSuccess(successMessage)
      setRejectingId(null)
      setRejectReason('')
      setRefreshCount((count) => count + 1)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()

        setError(
          'Access denied or security token expired. ' +
          'Verify your ADMIN session and try again.'
        )
      } else {
        setError(
          err.response?.data?.message ||
          err.message ||
          'Unable to update restaurant.'
        )
      }
    } finally {
      setUpdatingId(null)
    }
  }

  function handleStatusChange(restaurant) {
    const newStatus = !restaurant.open
    return runRestaurantAction(
      restaurant.id,
      () => updateRestaurantStatus(restaurant.id, newStatus),
      `${restaurant.name} is now ${newStatus ? 'open' : 'closed'}.`
    )
  }

  function handleApprove(restaurant) {
    return runRestaurantAction(
      restaurant.id,
      () => approveRestaurant(restaurant.id),
      `${restaurant.name} has been approved.`
    )
  }

  function handleRejectSubmit(event, restaurant) {
    event.preventDefault()

    if (!rejectReason.trim()) {
      setError('Please enter a rejection reason.')
      return
    }

    return runRestaurantAction(
      restaurant.id,
      () => rejectRestaurant(restaurant.id, rejectReason.trim()),
      `${restaurant.name} has been rejected.`
    )
  }

  function handleSuspensionToggle(restaurant) {
    const nextActive = restaurant.active === false
    return runRestaurantAction(
      restaurant.id,
      () =>
        updateRestaurantSuspension(
          restaurant.id,
          nextActive,
          nextActive ? '' : 'Suspended by administrator'
        ),
      `${restaurant.name} has been ${nextActive ? 'reactivated' : 'suspended'}.`
    )
  }

  const pendingCount = restaurants.filter(
    (r) => r.approvalStatus === 'PENDING'
  ).length

  const approvedCount = restaurants.filter(
    (r) => r.approvalStatus === 'APPROVED'
  ).length

  const openCount = restaurants.filter(
    (restaurant) => restaurant.open === true
  ).length

  const filteredRestaurants =
    approvalFilter === 'ALL'
      ? restaurants
      : restaurants.filter((r) => r.approvalStatus === approvalFilter)

  return (
    <main className="qb-page qb-section">
      <div className="container">

        {/* Page heading */}
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-2">
              QUICKBITE ADMIN
            </p>

            <h1 className="h2 mb-2">
              Manage Restaurants
            </h1>

            <p className="qb-text-muted mb-0">
              Approve partner onboarding, manage suspension, and update availability.
            </p>
          </div>

          {/* ADMIN navigation */}
          <div className="d-flex flex-wrap gap-2">
            <Link
              to="/admin"
              className="qb-btn qb-btn-outline"
            >
              Back to Dashboard
            </Link>

            <Link
              to="/admin/categories"
              className="qb-btn qb-btn-outline"
            >
              Manage Categories
            </Link>

            <Link
              to="/admin/users"
              className="qb-btn qb-btn-outline"
            >
              Manage Users
            </Link>

            <Link
              to="/admin/restaurants/new"
              className="qb-btn qb-btn-primary"
            >
              + Add Restaurant
            </Link>
          </div>
        </div>

        {/* Success feedback */}
        {success && (
          <div
            className="alert alert-success"
            role="status"
          >
            {success}
          </div>
        )}

        {/* Error feedback */}
        {error && (
          <div
            className="alert alert-danger"
            role="alert"
          >
            <p className="mb-2">{error}</p>

            <button
              type="button"
              className="btn btn-outline-danger"
              onClick={() => {
                setSuccess('')
                setRefreshCount((count) => count + 1)
              }}
            >
              Reload Restaurants
            </button>
          </div>
        )}

        {/* Summary cards */}
        {!loading && !error && (
          <div className="row g-3 mb-4">
            <div className="col-6 col-md-3">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">Total</p>
                <h2 className="h3 mb-0">{restaurants.length}</h2>
              </div>
            </div>

            <div className="col-6 col-md-3">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">Pending Review</p>
                <h2 className="h3 text-warning mb-0">{pendingCount}</h2>
              </div>
            </div>

            <div className="col-6 col-md-3">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">Approved</p>
                <h2 className="h3 text-success mb-0">{approvedCount}</h2>
              </div>
            </div>

            <div className="col-6 col-md-3">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">Currently Open</p>
                <h2 className="h3 qb-text-primary mb-0">{openCount}</h2>
              </div>
            </div>
          </div>
        )}

        {/* Approval filter tabs */}
        {!loading && (
          <div className="d-flex flex-wrap gap-2 mb-4" role="group" aria-label="Filter by approval status">
            {['ALL', 'PENDING', 'APPROVED', 'REJECTED'].map((status) => (
              <button
                key={status}
                type="button"
                className={`btn btn-sm ${
                  approvalFilter === status
                    ? 'btn-warning fw-semibold'
                    : 'btn-outline-secondary'
                }`}
                onClick={() => setApprovalFilter(status)}
              >
                {status === 'ALL' ? 'All Restaurants' : status}
              </button>
            ))}
          </div>
        )}

        {/* Loading state */}
        {loading && (
          <div
            className="text-center py-5"
            role="status"
          >
            <div
              className="spinner-border qb-text-primary"
              aria-hidden="true"
            />

            <p className="qb-text-muted mt-3">
              Loading restaurant management...
            </p>
          </div>
        )}

        {/* Empty state */}
        {!loading &&
          !error &&
          filteredRestaurants.length === 0 && (
            <div className="qb-card text-center">
              <h2 className="h5">
                No restaurants match this filter
              </h2>

              <p className="qb-text-muted mb-3">
                Switch filter or add a new restaurant to QuickBite.
              </p>

              <Link
                to="/admin/restaurants/new"
                className="qb-btn qb-btn-primary"
              >
                Add Restaurant
              </Link>
            </div>
          )}

        {/* Restaurant cards */}
        {!loading &&
          !error &&
          filteredRestaurants.length > 0 && (
            <div className="row g-4">

              {filteredRestaurants.map((restaurant) => (
                <div
                  className="col-12 col-md-6 col-xl-4"
                  key={restaurant.id}
                >
                  <article className="qb-card h-100 d-flex flex-column">

                    {/* Restaurant name and statuses */}
                    <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
                      <h2 className="h5 mb-0">
                        {restaurant.name}
                      </h2>

                      <span
                        className={`badge rounded-pill ${
                          restaurant.open
                            ? 'text-bg-success'
                            : 'text-bg-danger'
                        }`}
                      >
                        {restaurant.open ? 'Open' : 'Closed'}
                      </span>
                    </div>

                    <div className="d-flex flex-wrap gap-2 mb-3">
                      <span
                        className={`badge rounded-pill ${getApprovalBadgeClass(
                          restaurant.approvalStatus
                        )}`}
                      >
                        {restaurant.approvalStatus || 'APPROVED'}
                      </span>

                      <span
                        className={`badge rounded-pill ${
                          restaurant.active !== false
                            ? 'text-bg-success'
                            : 'text-bg-danger'
                        }`}
                      >
                        {restaurant.active !== false ? 'Active' : 'Suspended'}
                      </span>
                    </div>

                    {/* Restaurant information */}
                    <p className="qb-text-primary fw-semibold mb-1">
                      {restaurant.cuisineType}
                    </p>

                    <p className="qb-text-muted small mb-1">
                      {restaurant.city}
                      {restaurant.pinCode ? ` · PIN ${restaurant.pinCode}` : ''}
                    </p>

                    <p className="qb-text-muted small mb-2">
                      {restaurant.ownerName
                        ? `Owner: ${restaurant.ownerName}`
                        : 'Platform-managed (Admin)'}
                      {' · '}
                      Fee: {Number(restaurant.deliveryFee) > 0
                        ? `₹${Number(restaurant.deliveryFee).toFixed(2)}`
                        : 'Free'}
                    </p>

                    <p className="qb-text-muted small mb-3">
                      {restaurant.description ||
                        'No description provided.'}
                    </p>

                    {restaurant.approvalStatus === 'REJECTED' &&
                      restaurant.rejectionReason && (
                        <p className="text-danger small mb-3">
                          <strong>Rejection reason:</strong> {restaurant.rejectionReason}
                        </p>
                      )}

                    {/* Inline rejection reason form */}
                    {rejectingId === restaurant.id && (
                      <form
                        onSubmit={(e) => handleRejectSubmit(e, restaurant)}
                        className="mb-3 p-2 border rounded bg-light"
                      >
                        <label
                          htmlFor={`reject-reason-${restaurant.id}`}
                          className="qb-label small"
                        >
                          Rejection Reason *
                        </label>
                        <input
                          id={`reject-reason-${restaurant.id}`}
                          type="text"
                          className="qb-input mb-2"
                          value={rejectReason}
                          onChange={(e) => setRejectReason(e.target.value)}
                          maxLength={500}
                          required
                          placeholder="Enter reason for rejection"
                        />
                        <div className="d-flex gap-2">
                          <button
                            type="submit"
                            className="btn btn-danger btn-sm"
                            disabled={updatingId !== null}
                          >
                            Confirm Reject
                          </button>
                          <button
                            type="button"
                            className="btn btn-outline-secondary btn-sm"
                            onClick={() => {
                              setRejectingId(null)
                              setRejectReason('')
                            }}
                          >
                            Cancel
                          </button>
                        </div>
                      </form>
                    )}

                    {/* ADMIN actions */}
                    <div className="mt-auto d-grid gap-2">

                      {restaurant.approvalStatus !== 'APPROVED' && (
                        <button
                          type="button"
                          className="btn btn-success"
                          disabled={updatingId !== null}
                          onClick={() => handleApprove(restaurant)}
                        >
                          Approve Restaurant
                        </button>
                      )}

                      {restaurant.approvalStatus !== 'REJECTED' && (
                        <button
                          type="button"
                          className="btn btn-outline-danger"
                          disabled={updatingId !== null}
                          onClick={() => {
                            setRejectingId(restaurant.id)
                            setRejectReason('')
                          }}
                        >
                          Reject Restaurant
                        </button>
                      )}

                      <button
                        type="button"
                        className={`btn ${
                          restaurant.active !== false
                            ? 'btn-outline-warning'
                            : 'btn-outline-success'
                        }`}
                        disabled={updatingId !== null}
                        onClick={() => handleSuspensionToggle(restaurant)}
                      >
                        {restaurant.active !== false
                          ? 'Suspend Restaurant'
                          : 'Reactivate Restaurant'}
                      </button>

                      <Link
                        to={`/restaurants/${restaurant.id}`}
                        className="qb-btn qb-btn-outline"
                      >
                        View Details
                      </Link>

                      <Link
                        to={`/admin/restaurants/${restaurant.id}/edit`}
                        className="qb-btn qb-btn-outline"
                      >
                        Edit Restaurant
                      </Link>

                      <Link
                        to={`/admin/restaurants/${restaurant.id}/menu`}
                        className="qb-btn qb-btn-outline"
                      >
                        Manage Menu &amp; PINs
                      </Link>

                      <button
                        type="button"
                        className={`qb-btn ${
                          restaurant.open
                            ? 'qb-btn-outline'
                            : 'qb-btn-primary'
                        }`}
                        disabled={updatingId !== null}
                        onClick={() =>
                          handleStatusChange(restaurant)
                        }
                        aria-label={`${
                          restaurant.open ? 'Close' : 'Open'
                        } ${restaurant.name}`}
                      >
                        {updatingId === restaurant.id
                          ? 'Updating...'
                          : restaurant.open
                            ? 'Close Restaurant'
                            : 'Open Restaurant'}
                      </button>

                    </div>

                  </article>
                </div>
              ))}

            </div>
          )}

      </div>
    </main>
  )
}

export default AdminRestaurantPage
