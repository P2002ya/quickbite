import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  ArrowRight,
  Compass,
  MapPin,
  Search,
  Sparkles,
  Store,
  Utensils,
} from 'lucide-react'

import AlertMessage from '../components/common/AlertMessage'
import FoodItemCard from '../components/food/FoodItemCard'
import RestaurantCard from '../components/restaurant/RestaurantCard'
import SkeletonCard from '../components/common/SkeletonCard'

import { getActiveCategories } from '../api/categoryApi'
import { searchFoodItems } from '../api/foodItemApi'
import { getOpenRestaurants, searchRestaurants } from '../api/restaurantApi'
import useAuth from '../hooks/useAuth'
import useDeliveryLocation from '../hooks/useDeliveryLocation'

function Home() {
  const navigate = useNavigate()
  const { user, loading: authLoading } = useAuth()
  const {
    location,
    hasLocation,
    openSelector,
    applyManualLocation,
    clearLocation,
  } = useDeliveryLocation()

  const activePin = location?.pinCode || ''
  const [pinCode, setPinCode] = useState(activePin)
  const [query, setQuery] = useState('')
  const [pinError, setPinError] = useState('')

  const [categories, setCategories] = useState([])
  const [restaurants, setRestaurants] = useState([])
  const [meals, setMeals] = useState([])
  const [loadingData, setLoadingData] = useState(true)
  const [loadError, setLoadError] = useState('')
  const loadVersionRef = useRef(0)

  useEffect(() => {
    setPinCode(activePin)
  }, [activePin])

  useEffect(() => {
    let active = true
    const currentVersion = ++loadVersionRef.current

    async function loadMarketplacePreview() {
      setLoadingData(true)
      setLoadError('')
      try {
        const restPromise = activePin
          ? searchRestaurants({ pinCode: activePin })
          : getOpenRestaurants()
        const mealPromise = activePin
          ? searchFoodItems({ pinCode: activePin })
          : searchFoodItems()

        const [catRes, restRes, mealRes] = await Promise.all([
          getActiveCategories().catch(() => null),
          restPromise,
          mealPromise,
        ])

        if (!active || currentVersion !== loadVersionRef.current) return

        if (catRes?.success && Array.isArray(catRes.data)) {
          setCategories(catRes.data)
        }
        if (restRes?.success && Array.isArray(restRes.data)) {
          setRestaurants(restRes.data.slice(0, 6))
        } else {
          setRestaurants([])
        }
        if (mealRes?.success && Array.isArray(mealRes.data)) {
          setMeals(mealRes.data.slice(0, 6))
        } else {
          setMeals([])
        }
      } catch (err) {
        if (!active || currentVersion !== loadVersionRef.current) return
        setRestaurants([])
        setMeals([])
        setLoadError(
          err.response?.data?.message ||
            'Unable to load restaurants and meals right now. Please try again.'
        )
      } finally {
        if (active && currentVersion === loadVersionRef.current) {
          setLoadingData(false)
        }
      }
    }

    loadMarketplacePreview()
    return () => {
      active = false
    }
  }, [activePin])

  const dashboardPath =
    user?.role === 'ADMIN'
      ? '/admin'
      : user?.role === 'RESTAURANT_OWNER'
        ? '/owner'
        : user?.role === 'CUSTOMER'
          ? '/customer'
          : null

  async function handleHeroSearch(event) {
    event.preventDefault()
    const cleanPin = pinCode.trim()
    if (cleanPin && !/^[1-9][0-9]{5}$/.test(cleanPin)) {
      setPinError('Enter a valid 6-digit Indian PIN code (e.g. 411004).')
      return
    }
    setPinError('')

    if (cleanPin && cleanPin !== activePin) {
      await applyManualLocation({ pinCode: cleanPin })
    }

    const params = new URLSearchParams()
    if (query.trim()) params.set('query', query.trim())
    if (cleanPin) params.set('pinCode', cleanPin)
    const qs = params.toString()
    navigate(qs ? `/meals?${qs}` : '/meals')
  }

  return (
    <main className="qb-page">
      {/* Hero section */}
      <section className="qb-hero">
        <div className="container">
          <div className="row g-4 align-items-center">
            <div className="col-12 col-lg-7">
              <span className="qb-hero-badge mb-3">
                <Sparkles size={15} aria-hidden="true" />
                <span>Smart Budget &amp; Local Food Discovery</span>
              </span>

              <h1 className="display-5 fw-bold mb-3">
                Discover smarter. Spend better.{' '}
                <span className="qb-brand-accent">Order confidently.</span>
              </h1>

              <p className="lead qb-text-muted mb-4">
                Search verified local restaurants, filter meals by budget and delivery PIN code,
                and enjoy transparent server-verified pricing from kitchen to doorstep.
              </p>

              <form
                onSubmit={handleHeroSearch}
                className="qb-search-bar mb-3"
                aria-label="Search food by dish or PIN code"
              >
                <div className="row g-2 align-items-center">
                  <div className="col-12 col-sm-4">
                    <label htmlFor="heroPinCode" className="visually-hidden">
                      Delivery PIN Code
                    </label>
                    <div className="input-group">
                      <span className="input-group-text bg-white border-end-0 text-muted">
                        <MapPin size={16} aria-hidden="true" />
                      </span>
                      <input
                        id="heroPinCode"
                        type="text"
                        inputMode="numeric"
                        maxLength={6}
                        className="form-control border-start-0"
                        placeholder="PIN (e.g. 411004)"
                        value={pinCode}
                        onChange={(e) => {
                          setPinCode(e.target.value)
                          setPinError('')
                        }}
                      />
                    </div>
                  </div>

                  <div className="col-12 col-sm-5">
                    <label htmlFor="heroMealQuery" className="visually-hidden">
                      Search dishes or kitchens
                    </label>
                    <div className="input-group">
                      <span className="input-group-text bg-white border-end-0 text-muted">
                        <Search size={16} aria-hidden="true" />
                      </span>
                      <input
                        id="heroMealQuery"
                        type="search"
                        className="form-control border-start-0"
                        placeholder="Biryani, Masala Dosa, Paneer..."
                        value={query}
                        onChange={(e) => setQuery(e.target.value)}
                      />
                    </div>
                  </div>

                  <div className="col-12 col-sm-3">
                    <button type="submit" className="qb-btn qb-btn-primary w-100">
                      Find Meals
                    </button>
                  </div>
                </div>
              </form>

              {pinError && (
                <p className="small text-danger fw-semibold mb-3" role="alert">
                  {pinError}
                </p>
              )}

              <div className="d-flex flex-wrap gap-2">
                <Link to="/restaurants" className="qb-btn qb-btn-outline">
                  <Store size={17} aria-hidden="true" />
                  <span>Explore Restaurants</span>
                </Link>

                <Link to="/meals" className="qb-btn qb-btn-outline">
                  <Compass size={17} aria-hidden="true" />
                  <span>Smart Meal Finder</span>
                </Link>

                {!authLoading && dashboardPath && (
                  <Link to={dashboardPath} className="qb-btn qb-btn-primary">
                    <span>Open Dashboard</span>
                    <ArrowRight size={17} aria-hidden="true" />
                  </Link>
                )}
              </div>
            </div>

            <div className="col-12 col-lg-5">
              <div className="row g-3">
                <div className="col-6">
                  <img
                    src="/images/food/chicken-biryani.jpg"
                    alt="Spiced dum biryani served warm"
                    className="w-100 rounded-4 shadow-sm"
                    style={{ height: '190px', objectFit: 'cover' }}
                  />
                </div>
                <div className="col-6">
                  <img
                    src="/images/food/masala-dosa.jpg"
                    alt="Crispy South Indian masala dosa"
                    className="w-100 rounded-4 shadow-sm"
                    style={{ height: '190px', objectFit: 'cover' }}
                  />
                </div>
                <div className="col-12">
                  <img
                    src="/images/food/veg-thali.jpg"
                    alt="Fresh Indian thali platter"
                    className="w-100 rounded-4 shadow-sm"
                    style={{ height: '175px', objectFit: 'cover' }}
                  />
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Active Delivery Location Bar */}
      <section className="container pt-4">
        <div className="qb-card py-3 d-flex flex-wrap align-items-center justify-content-between gap-2">
          <div className="d-flex align-items-center gap-2 small">
            <MapPin size={17} className="qb-text-primary flex-shrink-0" aria-hidden="true" />
            {hasLocation ? (
              <span>
                Showing kitchens and meals serving{' '}
                <strong>
                  {location.city ? `${location.city} · ` : ''}PIN {activePin}
                </strong>
                {location.source === 'SAVED_ADDRESS' && location.label
                  ? ` (${location.label})`
                  : ''}
              </span>
            ) : (
              <span className="qb-text-muted">
                No delivery PIN selected — showing all open marketplace restaurants across cities.
              </span>
            )}
          </div>

          <div className="d-flex flex-wrap gap-2">
            <button
              type="button"
              className="btn btn-sm btn-warning fw-semibold"
              onClick={openSelector}
            >
              {hasLocation ? 'Change Location' : 'Set Delivery PIN'}
            </button>
            {hasLocation && (
              <button
                type="button"
                className="btn btn-sm btn-outline-secondary"
                onClick={clearLocation}
              >
                View All Areas
              </button>
            )}
          </div>
        </div>
      </section>

      {loadError && (
        <section className="container pt-3">
          <AlertMessage type="error" message={loadError} />
        </section>
      )}

      {/* Food Categories strip */}
      {categories.length > 0 && (
        <section className="container pt-4 pb-3" aria-label="Browse food categories">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
            <h2 className="h4 mb-0">Explore by Category</h2>
            <Link
              to={activePin ? `/meals?pinCode=${activePin}` : '/meals'}
              className="small fw-semibold"
            >
              View all dishes →
            </Link>
          </div>

          <div className="d-flex flex-wrap gap-2">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={
                  activePin
                    ? `/meals?categoryId=${cat.id}&pinCode=${activePin}`
                    : `/meals?categoryId=${cat.id}`
                }
                className="qb-category-pill"
              >
                <Utensils size={15} className="qb-text-primary" aria-hidden="true" />
                <span>{cat.name}</span>
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* Featured Open Restaurants */}
      <section className="container py-5">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
          <div>
            <p className="qb-text-primary fw-bold small mb-1">PARTNER KITCHENS</p>
            <h2 className="h3 mb-0">
              {hasLocation ? `Restaurants Delivering to ${activePin}` : 'Open Restaurants Nearby'}
            </h2>
          </div>
          <Link to="/restaurants" className="qb-btn qb-btn-outline btn-sm">
            All Restaurants
          </Link>
        </div>

        {loadingData ? (
          <SkeletonCard count={3} />
        ) : restaurants.length === 0 ? (
          <div className="qb-card text-center py-4">
            <p className="fw-semibold mb-1">
              {hasLocation
                ? `No open restaurants currently deliver to PIN ${activePin}`
                : 'No open restaurants are available right now.'}
            </p>
            <p className="qb-text-muted small mb-3">
              {hasLocation
                ? 'Try changing your delivery PIN code or browse all marketplace areas.'
                : 'Check back shortly as partner kitchens open.'}
            </p>
            {hasLocation && (
              <div className="d-flex flex-wrap justify-content-center gap-2">
                <button
                  type="button"
                  className="btn btn-sm btn-warning fw-semibold"
                  onClick={openSelector}
                >
                  Change PIN Code
                </button>
                <button
                  type="button"
                  className="btn btn-sm btn-outline-secondary"
                  onClick={clearLocation}
                >
                  View All Areas
                </button>
              </div>
            )}
          </div>
        ) : (
          <div className="row row-cols-1 row-cols-md-2 row-cols-lg-3 g-4">
            {restaurants.map((restaurant) => (
              <div className="col" key={restaurant.id}>
                <RestaurantCard restaurant={restaurant} />
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Featured Available Meals */}
      {(loadingData || meals.length > 0) && (
        <section className="container pb-5">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
            <div>
              <p className="qb-text-primary fw-bold small mb-1">READY TO ORDER</p>
              <h2 className="h3 mb-0">Popular Affordable Picks</h2>
            </div>
            <Link to="/meals" className="qb-btn qb-btn-outline btn-sm">
              Smart Meal Finder
            </Link>
          </div>

          {loadingData ? (
            <SkeletonCard count={3} />
          ) : (
            <div className="row row-cols-1 row-cols-md-2 row-cols-lg-3 g-4">
              {meals.map((item) => (
                <div className="col" key={item.id}>
                  <FoodItemCard item={item} showRestaurantLink />
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {/* Partner CTA */}
      <section className="container pb-5">
        <div className="qb-card d-flex flex-wrap justify-content-between align-items-center gap-4">
          <div style={{ maxWidth: '640px' }}>
            <p className="qb-text-primary fw-bold small mb-1">FOR RESTAURANT OWNERS</p>
            <h2 className="h4 mb-2">Partner Your Kitchen with QuickBite</h2>
            <p className="qb-text-muted mb-0">
              Onboard your restaurant, manage live dish availability and delivery PIN areas,
              and coordinate orders through an approval-verified partner dashboard.
            </p>
          </div>

          <Link to="/register-owner" className="qb-btn qb-btn-primary">
            <Store size={17} aria-hidden="true" />
            <span>Register as Partner</span>
          </Link>
        </div>
      </section>
    </main>
  )
}

export default Home
