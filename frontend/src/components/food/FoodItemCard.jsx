import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { Minus, Plus, Store } from 'lucide-react'

import useAuth from '../../hooks/useAuth'
import useCart from '../../hooks/useCart'
import { isSafeInternalPath, savePendingCartIntent } from '../../context/CartContext'
import { getFallbackFoodImage, getFoodItemImage } from '../../utils/foodImages'

function FoodItemCard({ item, showRestaurantLink = false, deliveryBlockedReason = '' }) {
  const navigate = useNavigate()
  const location = useLocation()
  const { isAuthenticated, isCustomer } = useAuth()
  const { cart, addItem, updateQuantity, removeItem, mutating } = useCart()
  const [busy, setBusy] = useState(false)

  if (!item) return null

  const imageSrc = getFoodItemImage(item)
  const priceFormatted = `₹${Number(item.price || 0).toFixed(2)}`
  const isAvailable = item.available === true
  const isDeliveryBlocked = Boolean(deliveryBlockedReason)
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
    if (!isAvailable || isDeliveryBlocked || busy || mutating) return

    if (!isAuthenticated) {
      const currentTarget = `${location.pathname}${location.search}`
      const safeReturnTo = isSafeInternalPath(currentTarget) ? currentTarget : '/'
      savePendingCartIntent({
        id: item.id,
        name: item.name,
        price: item.price,
        quantity: 1,
        returnTo: safeReturnTo,
      })
      navigate('/login', {
        state: {
          returnTo: safeReturnTo,
        },
      })
      return
    }

    if (!isCustomer) return

    setBusy(true)
    try {
      await addItem(item, 1)
    } finally {
      setBusy(false)
    }
  }

  async function handleDecrement() {
    if (!existingCartItem || busy || mutating) return
    setBusy(true)
    try {
      if (existingCartItem.quantity <= 1) {
        await removeItem(existingCartItem.id)
      } else {
        await updateQuantity(existingCartItem.id, existingCartItem.quantity - 1)
      }
    } finally {
      setBusy(false)
    }
  }

  async function handleIncrement() {
    if (!existingCartItem || isDeliveryBlocked || busy || mutating || existingCartItem.quantity >= 20) return
    setBusy(true)
    try {
      await updateQuantity(existingCartItem.id, existingCartItem.quantity + 1)
    } finally {
      setBusy(false)
    }
  }

  return (
    <article className="qb-dish-card">
      <div
        className="position-relative"
        style={{ height: '185px', background: 'var(--qb-primary-light)' }}
      >
        <img
          src={imageSrc}
          alt={item.name}
          className="w-100 h-100"
          style={{
            objectFit: 'cover',
            filter: isAvailable ? 'none' : 'grayscale(45%) opacity(0.8)',
          }}
          loading="lazy"
          decoding="async"
          onError={handleImageError}
        />

        <span
          className={`position-absolute top-0 start-0 m-2 qb-diet-mark ${
            item.vegetarian ? 'qb-diet-mark--veg' : 'qb-diet-mark--nonveg'
          }`}
        >
          <span
            aria-hidden="true"
            style={{
              width: '8px',
              height: '8px',
              borderRadius: '50%',
              backgroundColor: 'currentColor',
            }}
          />
          {item.vegetarian ? 'Veg' : 'Non-Veg'}
        </span>

        {!isAvailable && (
          <span className="position-absolute top-0 end-0 m-2 badge rounded-pill text-bg-dark">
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
          {item.description?.trim() || 'Freshly prepared dish from a verified QuickBite kitchen.'}
        </p>

        <div className="mb-2">
          {!isAuthenticated ? (
            <button
              type="button"
              className="qb-btn qb-btn-primary btn-sm w-100"
              disabled={!isAvailable || isDeliveryBlocked}
              title={isDeliveryBlocked ? deliveryBlockedReason : undefined}
              onClick={handleAddToCart}
            >
              {!isAvailable ? (
                'Currently Unavailable'
              ) : isDeliveryBlocked ? (
                'Outside Delivery Area'
              ) : (
                <>
                  <Plus size={16} aria-hidden="true" />
                  <span>Add</span>
                </>
              )}
            </button>
          ) : isCustomer ? (
            existingCartItem ? (
              <div className="d-flex align-items-center justify-content-between border border-warning rounded-3 bg-light px-2 py-1">
                <button
                  type="button"
                  className="btn btn-sm p-1 text-dark"
                  aria-label={`Decrease quantity for ${item.name}`}
                  disabled={busy || mutating}
                  onClick={handleDecrement}
                >
                  <Minus size={16} />
                </button>
                <span className="fw-bold small qb-text-primary" aria-live="polite">
                  {existingCartItem.quantity} in cart
                </span>
                <button
                  type="button"
                  className="btn btn-sm p-1 text-dark"
                  aria-label={`Increase quantity for ${item.name}`}
                  disabled={busy || mutating || isDeliveryBlocked || existingCartItem.quantity >= 20}
                  title={isDeliveryBlocked ? deliveryBlockedReason : undefined}
                  onClick={handleIncrement}
                >
                  <Plus size={16} />
                </button>
              </div>
            ) : (
              <button
                type="button"
                className="qb-btn qb-btn-primary btn-sm w-100"
                disabled={!isAvailable || isDeliveryBlocked || busy || mutating}
                title={isDeliveryBlocked ? deliveryBlockedReason : undefined}
                onClick={handleAddToCart}
              >
                {!isAvailable ? (
                  'Currently Unavailable'
                ) : isDeliveryBlocked ? (
                  'Outside Delivery Area'
                ) : busy ? (
                  'Adding...'
                ) : (
                  <>
                    <Plus size={16} aria-hidden="true" />
                    <span>Add</span>
                  </>
                )}
              </button>
            )
          ) : (
            <span className="small qb-text-muted d-block text-center py-1">
              Switch to a customer account to order
            </span>
          )}
        </div>

        {showRestaurantLink && item.restaurantId && (
          <div className="pt-2 border-top d-flex justify-content-between align-items-center gap-2">
            <div className="small min-width-0">
              <div className="fw-semibold text-truncate d-flex align-items-center gap-1">
                <Store size={14} className="qb-text-primary flex-shrink-0" aria-hidden="true" />
                <span className="text-truncate">{item.restaurantName}</span>
              </div>
              <div className="qb-text-muted text-truncate">
                {item.restaurantCity}
                {' · '}
                {Number(item.restaurantDeliveryFee) > 0
                  ? `₹${Number(item.restaurantDeliveryFee).toFixed(0)} delivery`
                  : 'Free delivery'}
              </div>
            </div>

            <Link
              to={`/restaurants/${item.restaurantId}`}
              className="qb-btn qb-btn-outline btn-sm flex-shrink-0"
              style={{ minHeight: '34px', padding: '4px 12px', fontSize: '0.82rem' }}
            >
              Menu
            </Link>
          </div>
        )}
      </div>
    </article>
  )
}

export default FoodItemCard
