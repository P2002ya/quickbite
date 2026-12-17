import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'

import useAuth from '../../hooks/useAuth'
import useCart from '../../hooks/useCart'
import { getFallbackFoodImage, getFoodItemImage } from '../../utils/foodImages'

function FoodItemCard({ item, showRestaurantLink = false }) {
  const navigate = useNavigate()
  const { isAuthenticated, isCustomer } = useAuth()
  const { cart, addItem, mutating } = useCart()
  const [adding, setAdding] = useState(false)

  if (!item) return null

  const imageSrc = getFoodItemImage(item)
  const priceFormatted = `₹${Number(item.price || 0).toFixed(2)}`
  const isAvailable = item.available === true
  const existingCartItem = (cart?.items || []).find(
    (ci) => ci.foodItemId === item.id
  )

  function handleImageError(event) {
    const img = event.currentTarget
    const fallback = getFallbackFoodImage()
    if (img.getAttribute('src') !== fallback) {
      img.src = fallback
    }
  }

  async function handleAddToCart() {
    if (!isAuthenticated) {
      navigate('/login')
      return
    }
    if (!isCustomer || !isAvailable || adding || mutating) return

    setAdding(true)
    try {
      await addItem(item, 1)
    } finally {
      setAdding(false)
    }
  }

  return (
    <article className="qb-card h-100 d-flex flex-column p-0 overflow-hidden">
      <div
        className="position-relative"
        style={{ height: '175px', background: 'var(--qb-primary-light)' }}
      >
        <img
          src={imageSrc}
          alt={item.name}
          className="w-100 h-100"
          style={{ objectFit: 'cover' }}
          loading="lazy"
          decoding="async"
          onError={handleImageError}
        />

        <span
          className={`position-absolute top-0 start-0 m-2 badge rounded-pill ${
            item.vegetarian ? 'text-bg-success' : 'text-bg-danger'
          }`}
        >
          {item.vegetarian ? 'Veg' : 'Non-Veg'}
        </span>

        {!isAvailable && (
          <span className="position-absolute top-0 end-0 m-2 badge rounded-pill text-bg-secondary">
            Unavailable
          </span>
        )}
      </div>

      <div className="p-3 d-flex flex-column flex-grow-1">
        <div className="d-flex justify-content-between align-items-start gap-2 mb-1">
          <h3 className="h6 fw-bold mb-0">{item.name}</h3>
          <span className="fw-bold qb-text-primary text-nowrap">{priceFormatted}</span>
        </div>

        <p className="small qb-text-muted mb-2">{item.categoryName}</p>

        <p className="small qb-text-muted mb-3 flex-grow-1">
          {item.description?.trim() || 'Freshly prepared dish from QuickBite partner kitchen.'}
        </p>

        <div className="d-flex justify-content-between align-items-center gap-2 mb-2">
          {!isAuthenticated ? (
            <button
              type="button"
              className="qb-btn qb-btn-outline btn-sm w-100"
              disabled={!isAvailable}
              onClick={handleAddToCart}
            >
              {isAvailable ? 'Sign in to Add' : 'Unavailable'}
            </button>
          ) : isCustomer ? (
            <button
              type="button"
              className="qb-btn qb-btn-primary btn-sm w-100"
              disabled={!isAvailable || adding || mutating}
              onClick={handleAddToCart}
            >
              {!isAvailable
                ? 'Unavailable'
                : adding
                  ? 'Adding...'
                  : existingCartItem
                    ? `Add Another (${existingCartItem.quantity} in cart)`
                    : 'Add to Cart'}
            </button>
          ) : (
            <span className="small qb-text-muted">Customer ordering only</span>
          )}
        </div>

        {showRestaurantLink && item.restaurantId && (
          <div className="pt-2 border-top d-flex justify-content-between align-items-center gap-2">
            <div className="small">
              <div className="fw-semibold">{item.restaurantName}</div>
              <div className="qb-text-muted">
                {item.restaurantCity}
                {' · '}
                {Number(item.restaurantDeliveryFee) > 0
                  ? `₹${Number(item.restaurantDeliveryFee).toFixed(0)} delivery`
                  : 'Free delivery'}
              </div>
            </div>

            <Link
              to={`/restaurants/${item.restaurantId}`}
              className="qb-btn qb-btn-outline btn-sm"
            >
              View Menu
            </Link>
          </div>
        )}
      </div>
    </article>
  )
}

export default FoodItemCard
