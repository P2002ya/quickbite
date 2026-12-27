import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { MapPin } from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import FoodItemCard from '../../components/food/FoodItemCard'

import { getActiveCategories } from '../../api/categoryApi'
import { searchFoodItems } from '../../api/foodItemApi'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

const initialFilters = {
  query: '',
  categoryId: '',
  vegetarian: '',
  maxPrice: '',
  pinCode: '',
}

const budgetPresets = [
  { label: 'Any Budget', value: '' },
  { label: 'Under ₹150', value: '150' },
  { label: 'Under ₹250', value: '250' },
  { label: 'Under ₹400', value: '400' },
]

function SmartMealFinderPage() {
  const [searchParams] = useSearchParams()
  const { cartCount } = useCart()
  const { location, hasLocation, openSelector, clearLocation } = useDeliveryLocation()
  const activeGlobalPin = location?.pinCode || ''
  const initialPin = searchParams.get('pinCode') || activeGlobalPin

  const seededInitial = {
    query: searchParams.get('query') || '',
    categoryId: searchParams.get('categoryId') || '',
    vegetarian: searchParams.get('vegetarian') || '',
    maxPrice: searchParams.get('maxPrice') || '',
    pinCode: initialPin,
  }

  const [categories, setCategories] = useState([])
  const [items, setItems] = useState([])
  const [filters, setFilters] = useState(seededInitial)
  const [appliedFilters, setAppliedFilters] = useState(seededInitial)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)
  const requestVersionRef = useRef(0)
  const prevGlobalPinRef = useRef(activeGlobalPin)

  useEffect(() => {
    if (prevGlobalPinRef.current !== activeGlobalPin) {
      prevGlobalPinRef.current = activeGlobalPin
      setFilters((prev) => ({ ...prev, pinCode: activeGlobalPin }))
      setAppliedFilters((prev) => ({ ...prev, pinCode: activeGlobalPin }))
    }
  }, [activeGlobalPin])

  useEffect(() => {
    let active = true
    getActiveCategories()
      .then((res) => {
        if (active && res?.success && Array.isArray(res.data)) {
          setCategories(res.data)
        }
      })
      .catch(() => {})
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    let active = true
    const currentVersion = ++requestVersionRef.current

    async function loadMeals() {
      setLoading(true)
      setError('')

      try {
        const res = await searchFoodItems(appliedFilters)
        if (!res?.success || !Array.isArray(res.data)) {
          throw new Error('Unable to load meal results.')
        }
        if (active && currentVersion === requestVersionRef.current) {
          setItems(res.data)
        }
      } catch (err) {
        if (active && currentVersion === requestVersionRef.current) {
          setItems([])
          setError(
            err.response?.data?.message ||
              err.message ||
              'Unable to search meals right now.'
          )
        }
      } finally {
        if (active && currentVersion === requestVersionRef.current) {
          setLoading(false)
        }
      }
    }

    loadMeals()

    return () => {
      active = false
    }
  }, [appliedFilters, refreshCount])

  function handleChange(event) {
    const { name, value } = event.target
    setFilters((prev) => ({ ...prev, [name]: value }))
  }

  function handleSearch(event) {
    event.preventDefault()

    const pin = filters.pinCode.trim()
    if (pin && !/^[1-9][0-9]{5}$/.test(pin)) {
      setError('Enter a valid 6-digit Indian PIN code (e.g. 411001).')
      return
    }

    setError('')
    setAppliedFilters({
      ...filters,
      query: filters.query.trim(),
      pinCode: pin,
    })
  }

  function handleBudgetPreset(value) {
    const next = { ...filters, maxPrice: value }
    setFilters(next)
    setAppliedFilters({
      ...next,
      query: next.query.trim(),
      pinCode: next.pinCode.trim(),
    })
  }

  function handleReset() {
    clearLocation()
    setFilters(initialFilters)
    setAppliedFilters(initialFilters)
    setError('')
    setRefreshCount((c) => c + 1)
  }

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="text-center mx-auto mb-4" style={{ maxWidth: '720px' }}>
          <p className="qb-text-primary fw-bold mb-2">SMART MEAL FINDER</p>
          <h1 className="display-6 fw-bold mb-2">
            Find Meals by Budget, Taste &amp; PIN Code
          </h1>
          <p className="qb-text-muted mb-0">
            Local flavours. Smarter choices. Filter dishes across open QuickBite partner kitchens.
          </p>
        </div>

        <div className="qb-card py-3 mb-4 d-flex flex-wrap align-items-center justify-content-between gap-2">
          <div className="d-flex align-items-center gap-2 small">
            <MapPin size={16} className="qb-text-primary flex-shrink-0" aria-hidden="true" />
            {hasLocation ? (
              <span>
                Filtering available dishes serving <strong>PIN {activeGlobalPin}</strong>
                {location.city ? ` (${location.city})` : ''}.
              </span>
            ) : (
              <span className="qb-text-muted">
                No global PIN selected — set a delivery PIN to view meals deliverable to your area.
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

        <form onSubmit={handleSearch} className="qb-card mb-4" aria-label="Smart Meal Finder filters">
          <div className="row g-3 align-items-end">
            <div className="col-12 col-md-6 col-lg-3">
              <label htmlFor="mealQuery" className="qb-label">
                Dish, Category or Kitchen
              </label>
              <input
                id="mealQuery"
                name="query"
                type="search"
                className="qb-input"
                placeholder="e.g. Paneer, Biryani, Pizza"
                value={filters.query}
                onChange={handleChange}
              />
            </div>

            <div className="col-12 col-md-6 col-lg-2">
              <label htmlFor="mealCategory" className="qb-label">
                Category
              </label>
              <select
                id="mealCategory"
                name="categoryId"
                className="qb-input"
                value={filters.categoryId}
                onChange={handleChange}
              >
                <option value="">All Categories</option>
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="col-6 col-md-4 col-lg-2">
              <label htmlFor="mealDiet" className="qb-label">
                Dietary Preference
              </label>
              <select
                id="mealDiet"
                name="vegetarian"
                className="qb-input"
                value={filters.vegetarian}
                onChange={handleChange}
              >
                <option value="">All (Veg &amp; Non-Veg)</option>
                <option value="true">Veg Only</option>
                <option value="false">Non-Veg Only</option>
              </select>
            </div>

            <div className="col-6 col-md-4 col-lg-2">
              <label htmlFor="mealMaxPrice" className="qb-label">
                Max Budget (₹)
              </label>
              <input
                id="mealMaxPrice"
                name="maxPrice"
                type="number"
                min="0"
                step="10"
                className="qb-input"
                placeholder="e.g. 250"
                value={filters.maxPrice}
                onChange={handleChange}
              />
            </div>

            <div className="col-12 col-md-4 col-lg-2">
              <label htmlFor="mealPinCode" className="qb-label">
                Delivery PIN Code
              </label>
              <input
                id="mealPinCode"
                name="pinCode"
                type="text"
                inputMode="numeric"
                maxLength={6}
                className="qb-input"
                placeholder="e.g. 411001"
                value={filters.pinCode}
                onChange={handleChange}
              />
            </div>

            <div className="col-12 col-lg-1">
              <button type="submit" className="qb-btn qb-btn-primary w-100">
                Find
              </button>
            </div>
          </div>

          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3 pt-3 border-top">
            <div className="d-flex flex-wrap align-items-center gap-2">
              <span className="small fw-semibold qb-text-muted">Quick Budget:</span>
              {budgetPresets.map((preset) => (
                <button
                  key={preset.label}
                  type="button"
                  className={`btn btn-sm ${
                    String(appliedFilters.maxPrice) === preset.value
                      ? 'btn-warning fw-semibold'
                      : 'btn-outline-secondary'
                  }`}
                  onClick={() => handleBudgetPreset(preset.value)}
                >
                  {preset.label}
                </button>
              ))}
            </div>

            <button
              type="button"
              className="btn btn-link px-0"
              onClick={handleReset}
            >
              Reset all filters
            </button>
          </div>
        </form>

        <AlertMessage type="error" message={error} onClose={() => setError('')} />

        {!loading && !error && (
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
            <p className="qb-text-muted mb-0" aria-live="polite">
              {items.length} meal(s) found
            </p>
            {cartCount > 0 && (
              <Link to="/cart" className="qb-btn qb-btn-outline btn-sm text-decoration-none">
                View Cart ({cartCount})
              </Link>
            )}
          </div>
        )}

        {loading && <LoadingSpinner message="Finding delicious meals..." />}

        {!loading && !error && items.length === 0 && (
          <div className="qb-card text-center py-5">
            <h2 className="h5">
              {appliedFilters.pinCode
                ? `No matching dishes deliver to PIN ${appliedFilters.pinCode}`
                : 'No matching meals found'}
            </h2>
            <p className="qb-text-muted mb-3">
              {appliedFilters.pinCode
                ? 'No available dishes match your filters for that delivery PIN code.'
                : 'Try increasing your budget, switching category, or clearing the PIN code filter.'}
            </p>
            <div className="d-flex flex-wrap justify-content-center gap-2">
              {appliedFilters.pinCode && (
                <button
                  type="button"
                  className="btn btn-warning fw-semibold"
                  onClick={openSelector}
                >
                  Change PIN Code
                </button>
              )}
              <button
                type="button"
                className="qb-btn qb-btn-outline"
                onClick={handleReset}
              >
                Show All Available Meals
              </button>
            </div>
          </div>
        )}

        {!loading && !error && items.length > 0 && (
          <div className="row row-cols-1 row-cols-md-2 row-cols-xl-3 g-4">
            {items.map((item) => (
              <div className="col" key={item.id}>
                <FoodItemCard item={item} showRestaurantLink />
              </div>
            ))}
          </div>
        )}
      </div>
    </main>
  )
}

export default SmartMealFinderPage
