
import { useEffect, useRef, useState } from 'react'
import { MapPin } from 'lucide-react'

import RestaurantCard from '../../components/restaurant/RestaurantCard'
import SkeletonCard from '../../components/common/SkeletonCard'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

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
  const { location, hasLocation, openSelector, clearLocation } = useDeliveryLocation()
  const activeGlobalPin = location?.pinCode || ''

  const [restaurants, setRestaurants] = useState([])
  const [filters, setFilters] = useState(() => ({
    ...emptyFilters,
    pinCode: activeGlobalPin,
  }))
  const [appliedFilters, setAppliedFilters] = useState(() => ({
    ...emptyFilters,
    pinCode: activeGlobalPin,
  }))

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)
  const requestVersionRef = useRef(0)

  useEffect(() => {
    setFilters((prev) => ({ ...prev, pinCode: activeGlobalPin }))
    setAppliedFilters((prev) => ({ ...prev, pinCode: activeGlobalPin }))
  }, [activeGlobalPin])

  // Load restaurant data from Spring Boot.
  useEffect(() => {
    let active = true
    const currentVersion = ++requestVersionRef.current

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

        if (active && currentVersion === requestVersionRef.current) {
          setRestaurants(response.data)
        }
      } catch (err) {
        if (active && currentVersion === requestVersionRef.current) {
          setRestaurants([])

          setError(
            err.response?.data?.message ||
            err.message ||
            'Unable to load restaurants.'
          )
        }
      } finally {
        if (active && currentVersion === requestVersionRef.current) {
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

    const cleanPin = filters.pinCode.trim()
    if (cleanPin && !/^[1-9][0-9]{5}$/.test(cleanPin)) {
      setError('Enter a valid 6-digit Indian PIN code (e.g. 411004).')
      return
    }

    setError('')
    setAppliedFilters({
      name: filters.name.trim(),
      city: filters.city.trim(),
      cuisineType: filters.cuisineType.trim(),
      pinCode: cleanPin,
    })
  }

  function handleClear() {
    clearLocation()
    setFilters({ ...emptyFilters })
    setAppliedFilters({ ...emptyFilters })
    setError('')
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
            {hasLocation
              ? `Showing partner kitchens delivering to PIN ${activeGlobalPin}${location.city ? ` (${location.city})` : ''}.`
              : 'Browse open kitchens across all areas, or set a delivery PIN for local coverage.'}
          </p>
        </div>
      </section>

      <section className="container pb-3">
        <div className="qb-card py-3 d-flex flex-wrap align-items-center justify-content-between gap-2">
          <div className="d-flex align-items-center gap-2 small">
            <MapPin size={16} className="qb-text-primary flex-shrink-0" aria-hidden="true" />
            {hasLocation ? (
              <span>
                Active delivery filter: <strong>PIN {activeGlobalPin}</strong>
              </span>
            ) : (
              <span className="qb-text-muted">
                No global PIN set — displaying restaurants from all cities.
              </span>
            )}
          </div>
          <button
            type="button"
            className="btn btn-sm btn-outline-warning text-dark fw-semibold"
            onClick={openSelector}
          >
            {hasLocation ? 'Change Location' : 'Set Delivery PIN'}
          </button>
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
          <SkeletonCard count={6} />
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
                {appliedFilters.pinCode
                  ? `No open restaurants deliver to PIN ${appliedFilters.pinCode}`
                  : 'No restaurants found'}
              </h3>

              <p className="qb-text-muted">
                {appliedFilters.pinCode
                  ? 'No active, approved open kitchen currently covers that PIN code with your selected filters.'
                  : 'Try changing your search filters or check again later.'}
              </p>

              <div className="d-flex flex-wrap justify-content-center gap-2">
                <button
                  type="button"
                  className="btn btn-warning fw-semibold"
                  onClick={openSelector}
                >
                  Change Delivery PIN
                </button>
                <button
                  type="button"
                  className="qb-btn qb-btn-outline"
                  onClick={handleClear}
                >
                  Show All Restaurants
                </button>
              </div>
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
