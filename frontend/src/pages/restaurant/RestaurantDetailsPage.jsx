import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { AlertTriangle, CheckCircle2, MapPin } from 'lucide-react'

import FoodItemCard from '../../components/food/FoodItemCard'
import { getRestaurantImage } from '../../components/restaurant/RestaurantCard'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

import {
  checkRestaurantServiceability,
  getRestaurantById,
  getRestaurantServiceAreas,
} from '../../api/restaurantApi'
import { getRestaurantMenu } from '../../api/foodItemApi'

import foodSpread from '../../assets/restaurants/food-spread.jpg'

function isValidDisplayPhone(value) {
  const digits = String(value || '').replace(/\D/g, '')
  if (!/^[6-9][0-9]{9}$/.test(digits)) {
    return false
  }
  if (/^(\d)\1+$/.test(digits)) {
    return false
  }
  return !['9876543210', '0123456789', '1234567890'].includes(digits)
}

function RestaurantDetailsPage() {
  const { id } = useParams()
  const { cartCount } = useCart()
  const { location, hasLocation, openSelector } = useDeliveryLocation()
  const activeGlobalPin = location?.pinCode || ''

  const [restaurant, setRestaurant] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [imageFailed, setImageFailed] = useState(false)
  const [retryCount, setRetryCount] = useState(0)

  const [globalPinStatus, setGlobalPinStatus] = useState(null)
  const [globalPinChecking, setGlobalPinChecking] = useState(false)
  const globalPinSeqRef = useRef(0)

  // Menu & filters
  const [menuCategories, setMenuCategories] = useState([])
  const [menuItems, setMenuItems] = useState([])
  const [menuLoading, setMenuLoading] = useState(true)
  const [menuFilters, setMenuFilters] = useState({
    search: '',
    categoryId: '',
    vegetarian: '',
    maxPrice: '',
  })

  // Service areas & PIN checker
  const [serviceAreas, setServiceAreas] = useState([])
  const [pinInput, setPinInput] = useState('')
  const [pinChecking, setPinChecking] = useState(false)
  const [pinResult, setPinResult] = useState(null)
  const [pinError, setPinError] = useState('')

  useEffect(() => {
    let active = true

    async function loadRestaurant() {
      setLoading(true)
      setError('')
      setRestaurant(null)
      setImageFailed(false)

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
        const [restRes, areaRes] = await Promise.all([
          getRestaurantById(restaurantId),
          getRestaurantServiceAreas(restaurantId).catch(() => null),
        ])

        if (!restRes?.success || !restRes.data) {
          throw new Error('Invalid restaurant response.')
        }

        if (active) {
          setRestaurant(restRes.data)
          setMenuCategories([])
          if (areaRes?.success && Array.isArray(areaRes.data)) {
            setServiceAreas(areaRes.data)
          }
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

  useEffect(() => {
    let active = true
    const restaurantId = Number(id)
    if (!restaurant || !Number.isSafeInteger(restaurantId)) return

    async function loadMenu() {
      setMenuLoading(true)
      try {
        const res = await getRestaurantMenu(restaurantId, menuFilters)
        if (active && res?.success && Array.isArray(res.data)) {
          setMenuItems(res.data)
          const hasAnyFilter =
            Boolean(menuFilters.search?.trim()) ||
            Boolean(menuFilters.categoryId) ||
            menuFilters.vegetarian !== '' ||
            Boolean(menuFilters.maxPrice)
          if (!hasAnyFilter) {
            const catMap = new Map()
            res.data.forEach((dish) => {
              if (dish?.categoryId && dish?.categoryName && !catMap.has(dish.categoryId)) {
                catMap.set(dish.categoryId, { id: dish.categoryId, name: dish.categoryName })
              }
            })
            setMenuCategories(Array.from(catMap.values()))
          }
        }
      } catch {
        if (active) {
          setMenuItems([])
        }
      } finally {
        if (active) {
          setMenuLoading(false)
        }
      }
    }

    loadMenu()

    return () => {
      active = false
    }
  }, [id, restaurant, menuFilters])

  useEffect(() => {
    const seq = ++globalPinSeqRef.current
    if (!restaurant?.id || !activeGlobalPin) {
      setGlobalPinStatus(null)
      setGlobalPinChecking(false)
      return
    }

    let active = true
    setGlobalPinChecking(true)
    checkRestaurantServiceability(restaurant.id, activeGlobalPin)
      .then((res) => {
        if (active && seq === globalPinSeqRef.current && res?.success) {
          setGlobalPinStatus(res.data)
        }
      })
      .catch(() => {
        if (active && seq === globalPinSeqRef.current) {
          setGlobalPinStatus(null)
        }
      })
      .finally(() => {
        if (active && seq === globalPinSeqRef.current) {
          setGlobalPinChecking(false)
        }
      })

    return () => {
      active = false
    }
  }, [restaurant?.id, activeGlobalPin])

  async function handlePinCheck(event) {
    event.preventDefault()
    setPinResult(null)
    setPinError('')

    const cleanPin = pinInput.trim()
    if (!/^[1-9][0-9]{5}$/.test(cleanPin)) {
      setPinError('Enter a valid 6-digit Indian PIN code (e.g. 411001).')
      return
    }

    setPinChecking(true)
    try {
      const res = await checkRestaurantServiceability(restaurant.id, cleanPin)
      if (res?.success && res.data) {
        setPinResult(res.data)
      }
    } catch (err) {
      setPinError(
        err.response?.data?.message || 'Unable to verify delivery PIN code.'
      )
    } finally {
      setPinChecking(false)
    }
  }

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
        <div
          className="qb-card text-center mx-auto"
          style={{ maxWidth: '640px' }}
        >
          <h1 className="h3 mb-3">Restaurant Unavailable</h1>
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

            <Link to="/restaurants" className="qb-btn qb-btn-outline">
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

  const imageSrc = imageFailed
    ? foodSpread
    : getRestaurantImage(restaurant)

  const numericRating = Number(rating)
  const hasRating =
    rating !== null &&
    rating !== undefined &&
    Number.isFinite(numericRating) &&
    numericRating > 0

  const isOpen = open === true
  const hasValidPhone = isValidDisplayPhone(phone)
  const infoColClass = hasValidPhone ? 'col-12 col-md-4' : 'col-12 col-md-6'

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <Link
          to="/restaurants"
          className="d-inline-flex align-items-center mb-4 fw-semibold"
        >
          <span aria-hidden="true">← </span>
          Back to Restaurants
        </Link>

        <article className="bg-white border rounded-4 overflow-hidden shadow-sm">
          <div
            className="position-relative"
            style={{
              height: 'clamp(220px, 36vw, 380px)',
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
                isOpen ? 'text-bg-success' : 'text-bg-danger'
              }`}
            >
              {isOpen ? 'Open' : 'Closed'}
            </span>
          </div>

          <div className="p-3 p-md-4 p-lg-5">
            <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4">
              <div>
                <p className="qb-text-primary fw-bold mb-2">
                  {cuisineType || 'Multi-cuisine'}
                </p>

                <h1 className="display-6 fw-bold mb-2">{name}</h1>

                <p className="qb-text-muted mb-0">
                  {city || 'Location unavailable'}
                  {restaurant.pinCode ? ` · PIN ${restaurant.pinCode}` : ''}
                </p>
              </div>

              <div className="rounded-3 bg-light border px-3 py-2 text-center">
                <div className="fw-bold fs-5">
                  {hasRating ? `★ ${numericRating.toFixed(1)}` : 'New'}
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

            <section className="mb-4">
              <h2 className="h5 mb-2">About This Restaurant</h2>
              <p className="qb-text-muted mb-0">
                {description?.trim() ||
                  'Discover delicious food from this restaurant.'}
              </p>
            </section>

            {hasLocation && (
              <section className="mb-4" aria-label="Selected delivery location compatibility">
                {globalPinChecking ? (
                  <div className="alert alert-light border small d-flex align-items-center gap-2">
                    <MapPin size={16} className="qb-text-primary" aria-hidden="true" />
                    <span>Checking delivery coverage for PIN {activeGlobalPin}...</span>
                  </div>
                ) : globalPinStatus?.serviceable ? (
                  <div className="alert alert-success small d-flex flex-wrap align-items-center justify-content-between gap-2">
                    <div className="d-flex align-items-center gap-2">
                      <CheckCircle2 size={17} aria-hidden="true" />
                      <span>
                        Delivers to your selected location: <strong>PIN {activeGlobalPin}</strong>
                        {globalPinStatus.areaName ? ` (${globalPinStatus.areaName})` : ''}.
                      </span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm btn-outline-success"
                      onClick={openSelector}
                    >
                      Change PIN
                    </button>
                  </div>
                ) : globalPinStatus && !globalPinStatus.serviceable ? (
                  <div className="alert alert-warning small d-flex flex-wrap align-items-center justify-content-between gap-2" role="alert">
                    <div className="d-flex align-items-start gap-2">
                      <AlertTriangle size={18} className="flex-shrink-0 mt-1" aria-hidden="true" />
                      <span>
                        <strong>Not deliverable to PIN {activeGlobalPin}:</strong> {name} does not
                        serve your selected delivery PIN. Switch location or explore kitchens
                        delivering to {activeGlobalPin}.
                      </span>
                    </div>
                    <div className="d-flex flex-wrap gap-2">
                      <button
                        type="button"
                        className="btn btn-sm btn-warning fw-semibold"
                        onClick={openSelector}
                      >
                        Change Location
                      </button>
                      <Link to="/restaurants" className="btn btn-sm btn-outline-dark">
                        Serviceable Kitchens
                      </Link>
                    </div>
                  </div>
                ) : null}
              </section>
            )}

            <section className="mb-4">
              <div className="row g-3">
                <div className={infoColClass}>
                  <div className="bg-light border rounded-3 p-3 h-100">
                    <p className="fw-semibold mb-1">Address</p>
                    <p className="qb-text-muted small mb-0">
                      {address || 'Address unavailable'}
                      {city ? `, ${city}` : ''}
                    </p>
                  </div>
                </div>

                {hasValidPhone && (
                  <div className={infoColClass}>
                    <div className="bg-light border rounded-3 p-3 h-100">
                      <p className="fw-semibold mb-1">Contact Number</p>
                      <p className="qb-text-muted small mb-0">{phone}</p>
                    </div>
                  </div>
                )}

                <div className={infoColClass}>
                  <div className="bg-light border rounded-3 p-3 h-100">
                    <p className="fw-semibold mb-2">Check Delivery PIN Code</p>
                    <form onSubmit={handlePinCheck} className="d-flex gap-2">
                      <input
                        type="text"
                        inputMode="numeric"
                        maxLength={6}
                        className="form-control form-control-sm"
                        placeholder="e.g. 411001"
                        value={pinInput}
                        onChange={(e) => {
                          setPinInput(e.target.value)
                          setPinError('')
                          setPinResult(null)
                        }}
                        aria-label="Check delivery PIN code"
                      />
                      <button
                        type="submit"
                        className="btn btn-sm btn-warning fw-semibold"
                        disabled={pinChecking}
                      >
                        {pinChecking ? '...' : 'Check'}
                      </button>
                    </form>

                    {pinError && (
                      <div className="text-danger small mt-2">{pinError}</div>
                    )}

                    {pinResult && (
                      <div
                        className={`small mt-2 fw-semibold ${
                          pinResult.serviceable ? 'text-success' : 'text-danger'
                        }`}
                      >
                        {pinResult.serviceable
                          ? `Delivers to ${pinResult.pinCode}${
                              pinResult.areaName ? ` (${pinResult.areaName})` : ''
                            }`
                          : `Does not deliver to ${pinResult.pinCode}`}
                      </div>
                    )}

                    {serviceAreas.length > 0 && (
                      <div className="mt-2 small qb-text-muted">
                        Service PINs:{' '}
                        {serviceAreas.map((a) => a.pinCode).join(', ')}
                      </div>
                    )}
                  </div>
                </div>
              </div>
            </section>

            {/* Public Menu Section */}
            <section className="border-top pt-4">
              <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-3">
                <div>
                  <h2 className="h4 mb-1">Food Menu</h2>
                  <p className="qb-text-muted small mb-0">
                    {menuItems.length} available dish(es) shown
                    {cartCount > 0 && (
                      <>
                        {' · '}
                        <Link to="/cart" className="fw-semibold">
                          View Cart ({cartCount})
                        </Link>
                      </>
                    )}
                  </p>
                </div>

                <div className="d-flex flex-wrap gap-2">
                  <input
                    type="search"
                    className="form-control form-control-sm"
                    style={{ width: '190px' }}
                    placeholder="Search dishes..."
                    aria-label="Search dishes in menu"
                    value={menuFilters.search}
                    onChange={(e) =>
                      setMenuFilters((prev) => ({ ...prev, search: e.target.value }))
                    }
                  />

                  <select
                    className="form-select form-select-sm"
                    style={{ width: '150px' }}
                    aria-label="Filter menu by category"
                    value={menuFilters.categoryId}
                    onChange={(e) =>
                      setMenuFilters((prev) => ({ ...prev, categoryId: e.target.value }))
                    }
                  >
                    <option value="">All Categories</option>
                    {menuCategories.map((cat) => (
                      <option key={cat.id} value={cat.id}>
                        {cat.name}
                      </option>
                    ))}
                  </select>

                  <select
                    className="form-select form-select-sm"
                    style={{ width: '130px' }}
                    aria-label="Filter menu by diet"
                    value={menuFilters.vegetarian}
                    onChange={(e) =>
                      setMenuFilters((prev) => ({ ...prev, vegetarian: e.target.value }))
                    }
                  >
                    <option value="">All Diet</option>
                    <option value="true">Veg Only</option>
                    <option value="false">Non-Veg</option>
                  </select>

                  <input
                    type="number"
                    min="0"
                    step="10"
                    className="form-control form-control-sm"
                    style={{ width: '125px' }}
                    placeholder="Max ₹"
                    aria-label="Maximum dish price"
                    value={menuFilters.maxPrice}
                    onChange={(e) =>
                      setMenuFilters((prev) => ({ ...prev, maxPrice: e.target.value }))
                    }
                  />
                </div>
              </div>

              {menuLoading ? (
                <div className="text-center py-4" role="status">
                  <div className="spinner-border qb-text-primary" aria-hidden="true" />
                  <p className="qb-text-muted small mt-2">Loading menu...</p>
                </div>
              ) : menuItems.length === 0 ? (
                <div className="bg-light border rounded-3 p-4 text-center">
                  <p className="fw-semibold mb-1">No matching dishes available</p>
                  <p className="qb-text-muted small mb-0">
                    Adjust your menu filters or check back when the kitchen adds dishes.
                  </p>
                </div>
              ) : (
                <div className="row row-cols-1 row-cols-md-2 row-cols-lg-3 g-4">
                  {menuItems.map((item) => (
                    <div className="col" key={item.id}>
                      <FoodItemCard
                        item={item}
                        deliveryBlockedReason={
                          hasLocation && !globalPinChecking && globalPinStatus && !globalPinStatus.serviceable
                            ? `${name} does not deliver to PIN ${activeGlobalPin}.`
                            : ''
                        }
                      />
                    </div>
                  ))}
                </div>
              )}
            </section>
          </div>
        </article>
      </div>
    </main>
  )
}

export default RestaurantDetailsPage
