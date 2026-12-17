
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'

import { getRestaurantById } from '../../api/restaurantApi'

import foodSpread from '../../assets/restaurants/food-spread.jpg'
import fineDining from '../../assets/restaurants/fine-dining.jpg'
import restaurantTable from '../../assets/restaurants/restaurant-table.jpg'

const restaurantPhotos = [
  foodSpread,
  fineDining,
  restaurantTable,
]

function RestaurantDetailsPage() {
  const { id } = useParams()

  const [restaurant, setRestaurant] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [imageFailed, setImageFailed] = useState(false)
  const [retryCount, setRetryCount] = useState(0)

  useEffect(() => {
    let active = true

    async function loadRestaurant() {
      setLoading(true)
      setError('')
      setRestaurant(null)
      setImageFailed(false)

      // Reject invalid route IDs before making an API request.
      const restaurantId = Number(id)

      if (
        !Number.isSafeInteger(restaurantId) ||
        restaurantId <= 0
      ) {
        setError('Invalid restaurant ID.')
        setLoading(false)
        return
      }

      try {
        const response = await getRestaurantById(restaurantId)

        if (!response?.success || !response.data) {
          throw new Error('Invalid restaurant response.')
        }

        if (active) {
          setRestaurant(response.data)
        }
      } catch (err) {
        if (active) {
          const message =
            err.response?.status === 404
              ? 'Restaurant not found.'
              : err.response?.data?.message ||
                err.message ||
                'Unable to load restaurant.'

          setError(message)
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

  function handleRetry() {
    setRetryCount((count) => count + 1)
  }

  if (loading) {
    return (
      <main className="qb-page container py-5">
        <div
          className="text-center py-5"
          role="status"
          aria-live="polite"
        >
          <div
            className="spinner-border qb-text-primary"
            aria-hidden="true"
          />
          <p className="mt-3 qb-text-muted">
            Loading restaurant details...
          </p>
        </div>
      </main>
    )
  }

  if (error || !restaurant) {
    return (
      <main className="qb-page container py-5">
        <div className="qb-card text-center mx-auto"
             style={{ maxWidth: '640px' }}>

          <h1 className="h3 mb-3">
            Restaurant Unavailable
          </h1>

          <p className="qb-text-muted">
            {error || 'Restaurant information is unavailable.'}
          </p>

          <div className="d-flex flex-wrap justify-content-center gap-3">
            <button
              type="button"
              className="qb-btn qb-btn-primary"
              onClick={handleRetry}
            >
              Try Again
            </button>

            <Link
              to="/restaurants"
              className="qb-btn qb-btn-outline"
            >
              Back to Restaurants
            </Link>
          </div>

        </div>
      </main>
    )
  }

  const {
    name,
    description,
    cuisineType,
    city,
    address,
    phone,
    open,
    rating,
  } = restaurant

  const imageIndex =
    Math.abs(Number(restaurant.id)) % restaurantPhotos.length

  const imageSrc = imageFailed
    ? foodSpread
    : restaurantPhotos[imageIndex]

  const numericRating = Number(rating)

  const hasRating =
    rating !== null &&
    rating !== undefined &&
    Number.isFinite(numericRating) &&
    numericRating > 0

  const isOpen = open === true

  return (
    <main className="qb-page qb-section">
      <div className="container">

        {/* Return to listing */}
        <Link
          to="/restaurants"
          className="d-inline-flex align-items-center mb-4 fw-semibold"
        >
          <span aria-hidden="true">← </span>
          Back to Restaurants
        </Link>

        <article className="bg-white border rounded-4 overflow-hidden shadow-sm">

          {/* Local restaurant photograph */}
          <div
            className="position-relative"
            style={{
              height: 'clamp(220px, 36vw, 400px)',
              background: 'var(--qb-primary-light)',
            }}
          >
            <img
              src={imageSrc}
              alt={`Illustrative dining photograph for ${name}`}
              className="w-100 h-100"
              style={{ objectFit: 'cover' }}
              onError={() => setImageFailed(true)}
            />

            <span
              className={`position-absolute top-0 start-0 m-3 badge rounded-pill px-3 py-2 ${
                isOpen
                  ? 'text-bg-success'
                  : 'text-bg-danger'
              }`}
            >
              {isOpen ? 'Open' : 'Closed'}
            </span>
          </div>

          <div className="p-3 p-md-4 p-lg-5">

            {/* Restaurant heading */}
            <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4">
              <div>
                <p className="qb-text-primary fw-bold mb-2">
                  {cuisineType || 'Multi-cuisine'}
                </p>

                <h1 className="display-6 fw-bold mb-2">
                  {name}
                </h1>

                <p className="qb-text-muted mb-0">
                  {city || 'Location unavailable'}
                </p>
              </div>

              <div className="rounded-3 bg-light border px-3 py-2 text-center">
                <div className="fw-bold fs-5">
                  {hasRating
                    ? `★ ${numericRating.toFixed(1)}`
                    : 'New'}
                </div>
                <small className="qb-text-muted d-block">
                  {hasRating ? 'Restaurant rating' : 'Not yet rated'}
                </small>
                <small className="qb-text-primary fw-semibold">
                  {Number(restaurant.deliveryFee) > 0
                    ? `Delivery: ₹${Number(restaurant.deliveryFee).toFixed(2)}`
                    : 'Free Delivery'}
                </small>
              </div>
            </div>

            {/* Description */}
            <section className="mb-4">
              <h2 className="h4 mb-3">
                About This Restaurant
              </h2>

              <p className="qb-text-muted mb-0">
                {description?.trim() ||
                  'Discover delicious food from this restaurant.'}
              </p>
            </section>

            {/* Location and contact information */}
            <section className="mb-4">
              <h2 className="h4 mb-3">
                Location & Contact
              </h2>

              <div className="row g-3">
                <div className="col-12 col-md-6">
                  <div className="bg-light border rounded-3 p-3 h-100">
                    <p className="fw-semibold mb-1">
                      Address
                    </p>

                    <p className="qb-text-muted mb-0">
                      {address || 'Address unavailable'}
                      {city ? `, ${city}` : ''}
                    </p>
                  </div>
                </div>

                <div className="col-12 col-md-6">
                  <div className="bg-light border rounded-3 p-3 h-100">
                    <p className="fw-semibold mb-1">
                      Contact Number
                    </p>

                    <p className="qb-text-muted mb-0">
                      {phone || 'Not available'}
                    </p>
                  </div>
                </div>
              </div>
            </section>

            {/* Menu will be implemented in Phase 7 */}
            <section className="border-top pt-4">
              <h2 className="h4 mb-2">
                Food Menu
              </h2>

              <p className="qb-text-muted mb-0">
                Menu items will become available
                in the upcoming food management phase.
              </p>
            </section>

          </div>
        </article>

      </div>
    </main>
  )
}

export default RestaurantDetailsPage
