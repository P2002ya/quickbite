
import { useState } from 'react'
import { Link } from 'react-router-dom'

import RestaurantForm from '../../components/restaurant/RestaurantForm'

import { createRestaurant } from '../../api/restaurantApi'
import { clearCsrfToken } from '../../api/csrfService'

function CreateRestaurantPage() {
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [createdRestaurant, setCreatedRestaurant] =
    useState(null)

  async function handleCreateRestaurant(formData) {
    if (submitting || createdRestaurant) return

    setSubmitting(true)
    setError('')

    try {
      const response = await createRestaurant(formData)

      if (
        response?.success !== true ||
        !response?.data?.id
      ) {
        throw new Error(
          'Restaurant response could not be verified. ' +
          'Check Manage Restaurants before trying again.'
        )
      }

      setCreatedRestaurant(response.data)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()

        setError(
          'Access denied or security token expired. ' +
          'Verify your ADMIN session and try again.'
        )
      } else if (err.response?.status === 401) {
        setError(
          'Your login session has expired. ' +
          'Please sign in again as ADMIN.'
        )
      } else if (err.response?.status === 400) {
        setError(
          err.response?.data?.message ||
          'Please check the restaurant details.'
        )
      } else if (!err.response) {
        setError(
          'Unable to confirm whether the restaurant was created. ' +
          'Check Manage Restaurants before trying again.'
        )
      } else {
        setError(
          err.response?.data?.message ||
          err.message ||
          'Unable to create restaurant.'
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="qb-page qb-section">
      <div className="container">

        {/* Page heading */}
        <div
          className="mx-auto"
          style={{ maxWidth: '800px' }}
        >
          <div className="mb-4">

            <Link
              to="/admin/restaurants"
              className="d-inline-block fw-semibold mb-3"
            >
              ← Back to Manage Restaurants
            </Link>

            <p className="qb-text-primary fw-bold mb-2">
              QUICKBITE ADMIN
            </p>

            <h1 className="h2 mb-2">
              Add New Restaurant
            </h1>

            <p className="qb-text-muted">
              Enter the restaurant information below.
              All required fields must be completed.
            </p>

          </div>

          {/* API error */}
          {error && (
            <div
              className="alert alert-danger"
              role="alert"
            >
              {error}
            </div>
          )}

          {/* Restaurant successfully created */}
          {createdRestaurant ? (
            <div
              className="qb-card"
              role="status"
            >
              <div className="alert alert-success">
                Restaurant created successfully!
              </div>

              <h2 className="h4 mb-3">
                {createdRestaurant.name}
              </h2>

              <p className="qb-text-muted">
                <strong>Restaurant ID:</strong>{' '}
                {createdRestaurant.id}
              </p>

              <p className="qb-text-muted">
                <strong>City:</strong>{' '}
                {createdRestaurant.city}
              </p>

              <p className="qb-text-muted">
                <strong>Cuisine:</strong>{' '}
                {createdRestaurant.cuisineType}
              </p>

              <div className="d-flex flex-wrap gap-3 mt-4">

                <Link
                  to="/admin/restaurants"
                  className="qb-btn qb-btn-primary"
                >
                  Manage Restaurants
                </Link>

                <Link
                  to={`/restaurants/${createdRestaurant.id}`}
                  className="qb-btn qb-btn-outline"
                >
                  View Restaurant
                </Link>

              </div>
            </div>
          ) : (
            <RestaurantForm
              onSubmit={handleCreateRestaurant}
              submitting={submitting}
              submitLabel="Create Restaurant"
            />
          )}

        </div>
      </div>
    </main>
  )
}

export default CreateRestaurantPage
