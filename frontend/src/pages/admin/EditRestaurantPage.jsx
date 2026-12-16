
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'

import RestaurantForm from '../../components/restaurant/RestaurantForm'

import {
  getAdminRestaurantById,
  updateRestaurant,
} from '../../api/restaurantApi'

import { clearCsrfToken } from '../../api/csrfService'

function EditRestaurantPage() {
  const { id } = useParams()

  const [restaurant, setRestaurant] = useState(null)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [savedRestaurant, setSavedRestaurant] = useState(null)
  const [retryCount, setRetryCount] = useState(0)

  // Fetch restaurant details for editing.
  useEffect(() => {
    let active = true

    async function loadRestaurant() {
      setLoading(true)
      setError('')
      setRestaurant(null)

      const restaurantId = Number(id)

      if (
        !/^\d+$/.test(id || '') ||
        !Number.isSafeInteger(restaurantId) ||
        restaurantId <= 0
      ) {
        setError('Invalid restaurant ID.')
        setLoading(false)
        return
      }

      try {
        const response = await getAdminRestaurantById(
          restaurantId
        )

        if (
          response?.success !== true ||
          !response?.data?.id
        ) {
          throw new Error('Invalid restaurant response.')
        }

        if (active) {
          setRestaurant(response.data)
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.status === 404
              ? 'Restaurant not found.'
              : err.response?.status === 401
                ? 'Please log in as ADMIN.'
                : err.response?.status === 403
                  ? 'ADMIN access denied.'
                  : err.response?.data?.message ||
                    err.message ||
                    'Unable to load restaurant.'
          )
        }
      } finally {
        if (active) {
          setLoading(false)
        }
      }
    }

    loadRestaurant()

    return () => {
      active = false
    }
  }, [id, retryCount])

  // Submit updated restaurant details.
  async function handleUpdateRestaurant(formData) {
    if (submitting || savedRestaurant || !restaurant) {
      return
    }

    setSubmitting(true)
    setError('')

    try {
      const response = await updateRestaurant(
        restaurant.id,
        formData
      )

      if (
        response?.success !== true ||
        response?.data?.id !== restaurant.id
      ) {
        throw new Error(
          'Unable to verify the update. ' +
          'Check Manage Restaurants before retrying.'
        )
      }

      setSavedRestaurant(response.data)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()

        setError(
          'Access denied or security token expired. ' +
          'Verify your ADMIN login and try again.'
        )
      } else if (err.response?.status === 401) {
        setError(
          'Your login session expired. Sign in again.'
        )
      } else if (err.response?.status === 400) {
        setError(
          err.response?.data?.message ||
          'Please check the restaurant details.'
        )
      } else if (!err.response) {
        setError(
          'Unable to confirm whether the update was saved. ' +
          'Check the restaurant details before retrying.'
        )
      } else {
        setError(
          err.response?.data?.message ||
          err.message ||
          'Unable to update restaurant.'
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div
          className="mx-auto"
          style={{ maxWidth: '800px' }}
        >

          <Link
            to="/admin/restaurants"
            className="d-inline-block fw-semibold mb-4"
          >
            ← Back to Manage Restaurants
          </Link>

          <p className="qb-text-primary fw-bold mb-2">
            QUICKBITE ADMIN
          </p>

          <h1 className="h2 mb-2">
            Edit Restaurant
          </h1>

          <p className="qb-text-muted mb-4">
            Update the restaurant information below.
          </p>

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

              <p className="mt-3 qb-text-muted">
                Loading restaurant details...
              </p>
            </div>
          )}

          {/* API error */}
          {error && (
            <div
              className="alert alert-danger"
              role="alert"
            >
              <p className="mb-2">{error}</p>

              {!restaurant && (
                <button
                  type="button"
                  className="btn btn-outline-danger"
                  onClick={() =>
                    setRetryCount((count) => count + 1)
                  }
                >
                  Try Again
                </button>
              )}
            </div>
          )}

          {/* Success state */}
          {!loading && savedRestaurant && (
            <div className="qb-card">
              <div
                className="alert alert-success"
                role="status"
              >
                Restaurant updated successfully!
              </div>

              <h2 className="h4 mb-3">
                {savedRestaurant.name}
              </h2>

              <p className="qb-text-muted">
                <strong>City:</strong>{' '}
                {savedRestaurant.city}
              </p>

              <p className="qb-text-muted">
                <strong>Cuisine:</strong>{' '}
                {savedRestaurant.cuisineType}
              </p>

              <div className="d-flex flex-wrap gap-3 mt-4">
                <Link
                  to="/admin/restaurants"
                  className="qb-btn qb-btn-primary"
                >
                  Manage Restaurants
                </Link>

                <Link
                  to={`/restaurants/${savedRestaurant.id}`}
                  className="qb-btn qb-btn-outline"
                >
                  View Restaurant
                </Link>
              </div>
            </div>
          )}

          {/* Reusable edit form */}
          {!loading &&
            restaurant &&
            !savedRestaurant && (
              <RestaurantForm
                key={restaurant.id}
                initialValues={{
                  name: restaurant.name ?? '',
                  description: restaurant.description ?? '',
                  cuisineType: restaurant.cuisineType ?? '',
                  address: restaurant.address ?? '',
                  city: restaurant.city ?? '',
                  phone: restaurant.phone ?? '',
                }}
                onSubmit={handleUpdateRestaurant}
                submitting={submitting}
                submitLabel="Update Restaurant"
              />
            )}

        </div>
      </div>
    </main>
  )
}

export default EditRestaurantPage
