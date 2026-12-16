
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import {
  getAdminRestaurants,
  updateRestaurantStatus,
} from '../../api/restaurantApi'

import { clearCsrfToken } from '../../api/csrfService'

function AdminRestaurantPage() {
  const [restaurants, setRestaurants] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [updatingId, setUpdatingId] = useState(null)
  const [refreshCount, setRefreshCount] = useState(0)

  // Load all restaurants, including closed ones.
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

  // Open or close a restaurant.
  async function handleStatusChange(restaurant) {
    if (updatingId !== null) return

    const newStatus = !restaurant.open

    setUpdatingId(restaurant.id)
    setError('')
    setSuccess('')

    try {
      const response = await updateRestaurantStatus(
        restaurant.id,
        newStatus
      )

      if (!response?.success) {
        throw new Error('Unable to update restaurant status.')
      }

      setSuccess(
        `${restaurant.name} is now ${
          newStatus ? 'open' : 'closed'
        }.`
      )

      // Refresh the data from the backend.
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
          'Unable to update restaurant status.'
        )
      }
    } finally {
      setUpdatingId(null)
    }
  }

  const openCount = restaurants.filter(
    (restaurant) => restaurant.open === true
  ).length

  const closedCount = restaurants.length - openCount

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
              Create, edit and manage restaurant availability.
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

            {/* NEW: Create restaurant */}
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

            <div className="col-12 col-md-4">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">
                  Total Restaurants
                </p>

                <h2 className="h3 mb-0">
                  {restaurants.length}
                </h2>
              </div>
            </div>

            <div className="col-6 col-md-4">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">
                  Open
                </p>

                <h2 className="h3 text-success mb-0">
                  {openCount}
                </h2>
              </div>
            </div>

            <div className="col-6 col-md-4">
              <div className="qb-card h-100">
                <p className="qb-text-muted mb-1">
                  Closed
                </p>

                <h2 className="h3 text-danger mb-0">
                  {closedCount}
                </h2>
              </div>
            </div>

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
          restaurants.length === 0 && (
            <div className="qb-card text-center">
              <h2 className="h5">
                No restaurants available
              </h2>

              <p className="qb-text-muted mb-3">
                Add your first restaurant to QuickBite.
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
          restaurants.length > 0 && (
            <div className="row g-4">

              {restaurants.map((restaurant) => (
                <div
                  className="col-12 col-md-6 col-xl-4"
                  key={restaurant.id}
                >
                  <article className="qb-card h-100 d-flex flex-column">

                    {/* Restaurant name and status */}
                    <div className="d-flex justify-content-between align-items-start gap-2 mb-3">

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
                        {restaurant.open
                          ? 'Open'
                          : 'Closed'}
                      </span>
                    </div>

                    {/* Restaurant information */}
                    <p className="qb-text-primary fw-semibold mb-2">
                      {restaurant.cuisineType}
                    </p>

                    <p className="qb-text-muted small mb-2">
                      {restaurant.city}
                    </p>

                    <p className="qb-text-muted small mb-4">
                      {restaurant.description ||
                        'No description provided.'}
                    </p>

                    {/* ADMIN actions */}
                    <div className="mt-auto d-grid gap-2">

                      {/* Existing: View details */}
                      <Link
                        to={`/restaurants/${restaurant.id}`}
                        className="qb-btn qb-btn-outline"
                      >
                        View Details
                      </Link>

                      {/* NEW: Edit restaurant */}
                      <Link
                        to={`/admin/restaurants/${restaurant.id}/edit`}
                        className="qb-btn qb-btn-outline"
                      >
                        Edit Restaurant
                      </Link>

                      {/* Existing: Open / close */}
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
