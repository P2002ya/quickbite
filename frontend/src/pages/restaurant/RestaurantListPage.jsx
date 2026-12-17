
import { useEffect, useState } from 'react'

import RestaurantCard from '../../components/restaurant/RestaurantCard'

import {
  getOpenRestaurants,
  searchRestaurants,
} from '../../api/restaurantApi'

const emptyFilters = {
  name: '',
  city: '',
  cuisineType: '',
  pinCode: '',
}

function RestaurantListPage() {
  const [restaurants, setRestaurants] = useState([])
  const [filters, setFilters] = useState(emptyFilters)
  const [appliedFilters, setAppliedFilters] =
    useState(emptyFilters)

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  // Load restaurant data from Spring Boot.
  useEffect(() => {
    let active = true

    async function loadRestaurants() {
      setLoading(true)
      setError('')

      try {
        const hasFilters = Object.values(
          appliedFilters
        ).some((value) => value.trim() !== '')

        const response = hasFilters
          ? await searchRestaurants(appliedFilters)
          : await getOpenRestaurants()

        if (!response?.success ||
            !Array.isArray(response.data)) {
          throw new Error(
            'Invalid restaurant response from server.'
          )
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
  }, [appliedFilters, refreshCount])

  function handleInputChange(event) {
    const { name, value } = event.target

    setFilters((previous) => ({
      ...previous,
      [name]: value,
    }))
  }

  function handleSearch(event) {
    event.preventDefault()

    setAppliedFilters({
      name: filters.name.trim(),
      city: filters.city.trim(),
      cuisineType: filters.cuisineType.trim(),
      pinCode: filters.pinCode.trim(),
    })
  }

  function handleClear() {
    setFilters({ ...emptyFilters })
    setAppliedFilters({ ...emptyFilters })
    setRefreshCount((count) => count + 1)
  }

  function handleRetry() {
    setRefreshCount((count) => count + 1)
  }

  return (
    <main className="qb-page">

      {/* Page introduction */}
      <section className="container pt-5 pb-4">
        <div className="text-center mx-auto"
             style={{ maxWidth: '680px' }}>

          <p className="fw-bold qb-text-primary mb-2">
            EXPLORE QUICKBITE
          </p>

          <h1 className="display-5 fw-bold mb-3">
            Discover Restaurants
          </h1>

          <p className="qb-text-muted fs-5">
            Find delicious food from restaurants
            around your city.
          </p>
        </div>
      </section>

      {/* Search and filters */}
      <section className="container pb-4">
        <form
          onSubmit={handleSearch}
          className="qb-card"
          aria-label="Search restaurants"
        >
          <div className="row g-3 align-items-end">

            <div className="col-12 col-lg-3">
              <label
                htmlFor="restaurantName"
                className="qb-label"
              >
                Restaurant Name
              </label>

              <input
                id="restaurantName"
                name="name"
                type="search"
                className="qb-input"
                placeholder="Search restaurants"
                value={filters.name}
                onChange={handleInputChange}
              />
            </div>

            <div className="col-12 col-md-4 col-lg-3">
              <label
                htmlFor="restaurantCity"
                className="qb-label"
              >
                City
              </label>

              <input
                id="restaurantCity"
                name="city"
                type="text"
                className="qb-input"
                placeholder="e.g. Pune"
                value={filters.city}
                onChange={handleInputChange}
              />
            </div>

            <div className="col-12 col-md-4 col-lg-2">
              <label
                htmlFor="restaurantCuisine"
                className="qb-label"
              >
                Cuisine
              </label>

              <input
                id="restaurantCuisine"
                name="cuisineType"
                type="text"
                className="qb-input"
                placeholder="e.g. Indian"
                value={filters.cuisineType}
                onChange={handleInputChange}
              />
            </div>

            <div className="col-12 col-md-4 col-lg-2">
              <label
                htmlFor="restaurantPinCode"
                className="qb-label"
              >
                Delivery PIN Code
              </label>

              <input
                id="restaurantPinCode"
                name="pinCode"
                type="text"
                inputMode="numeric"
                maxLength={6}
                className="qb-input"
                placeholder="e.g. 411001"
                value={filters.pinCode}
                onChange={handleInputChange}
              />
            </div>

            <div className="col-12 col-lg-2">
              <button
                type="submit"
                className="qb-btn qb-btn-primary w-100"
              >
                Search
              </button>
            </div>

          </div>

          <div className="mt-3">
            <button
              type="button"
              onClick={handleClear}
              className="btn btn-link px-0"
            >
              Clear all filters
            </button>
          </div>
        </form>
      </section>

      {/* Restaurant results */}
      <section className="container pb-5">

        <div className="d-flex flex-wrap align-items-center justify-content-between gap-3 mb-4">
          <div>
            <h2 className="h4 mb-1">
              Available Restaurants
            </h2>

            {!loading && !error && (
              <p className="qb-text-muted mb-0"
                 aria-live="polite">
                {restaurants.length} restaurant(s) found
              </p>
            )}
          </div>
        </div>

        {/* Loading state */}
        {loading && (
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
              Loading restaurants...
            </p>
          </div>
        )}

        {/* Error state */}
        {!loading && error && (
          <div className="alert alert-danger"
               role="alert">

            <h3 className="h6">
              Could not load restaurants
            </h3>

            <p>{error}</p>

            <button
              type="button"
              className="btn btn-outline-danger"
              onClick={handleRetry}
            >
              Try Again
            </button>
          </div>
        )}

        {/* Empty state */}
        {!loading &&
          !error &&
          restaurants.length === 0 && (
            <div className="qb-card text-center py-5">

              <h3 className="h5">
                No restaurants found
              </h3>

              <p className="qb-text-muted">
                Try changing your search filters
                or check again later.
              </p>

              <button
                type="button"
                className="qb-btn qb-btn-outline mx-auto"
                onClick={handleClear}
              >
                Show All Restaurants
              </button>
            </div>
          )}

        {/* Reusable restaurant cards */}
        {!loading &&
          !error &&
          restaurants.length > 0 && (
            <div className="row row-cols-1 row-cols-md-2 row-cols-xl-3 g-4">

              {restaurants.map((restaurant) => (
                <div
                  className="col"
                  key={restaurant.id}
                >
                  <RestaurantCard
                    restaurant={restaurant}
                  />
                </div>
              ))}

            </div>
          )}

      </section>
    </main>
  )
}

export default RestaurantListPage
