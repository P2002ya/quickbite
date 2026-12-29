import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { AlertTriangle, MapPin, RefreshCw } from 'lucide-react'

import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'
import { getFallbackFoodImage, getFoodItemImage } from '../../utils/foodImages'

function formatMoney(value) {
  return `₹${Number(value || 0).toFixed(2)}`
}

function CartPage() {
  const {
    cart,
    loading,
    mutating,
    suggestions,
    locationAlternatives,
    validateCartWithGuardian,
    addItem,
    updateQuantity,
    removeItem,
    replaceUnavailableItem,
    clearCustomerCart,
  } = useCart()

  const [confirmingClear, setConfirmingClear] = useState(false)
  const { location, hasLocation, openSelector } = useDeliveryLocation()
  const activePin = location?.pinCode || ''

  useEffect(() => {
    if (cart?.empty) {
      setConfirmingClear(false)
    }
  }, [cart?.empty])

  function handleImageError(event) {
    const img = event.currentTarget
    const fallback = getFallbackFoodImage()
    if (img.getAttribute('src') !== fallback) {
      img.src = fallback
    }
  }

  async function handleConfirmedClear() {
    setConfirmingClear(false)
    await clearCustomerCart()
  }

  const items = Array.isArray(cart?.items) ? cart.items : []
  const warnings = Array.isArray(cart?.warnings) ? cart.warnings : []
  const locationMissing = !cart?.empty && (!hasLocation || !cart?.deliveryPinCode)
  const locationBlocked = Boolean(!cart?.empty && hasLocation && cart?.deliveryPinCode && !cart?.locationServiceable)

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">INTELLIGENT CART GUARDIAN</p>
            <h1 className="display-6 fw-bold mb-1">Your Shopping Cart</h1>
            <p className="qb-text-muted mb-0">
              Live pricing, availability, and single-restaurant order verification.
            </p>
          </div>

          <div className="d-flex flex-wrap gap-2">
            <Button
              type="button"
              variant="outline"
              disabled={loading || mutating}
              onClick={validateCartWithGuardian}
            >
              Re-check Cart
            </Button>

            {!cart?.empty && !confirmingClear && (
              <Button
                type="button"
                variant="outline"
                disabled={mutating}
                onClick={() => setConfirmingClear(true)}
              >
                Clear Cart
              </Button>
            )}
          </div>
        </div>

        {confirmingClear && !cart?.empty && (
          <div
            className="alert alert-warning d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4"
            role="alert"
          >
            <span className="small fw-semibold mb-0">
              Remove all items from your cart for {cart?.restaurantName || 'this restaurant'}?
            </span>
            <div className="d-flex gap-2">
              <button
                type="button"
                className="btn btn-sm btn-danger"
                disabled={mutating}
                onClick={handleConfirmedClear}
              >
                Confirm Clear
              </button>
              <button
                type="button"
                className="btn btn-sm btn-outline-dark"
                disabled={mutating}
                onClick={() => setConfirmingClear(false)}
              >
                Keep Items
              </button>
            </div>
          </div>
        )}

        {loading ? (
          <LoadingSpinner message="Validating your cart items..." />
        ) : cart?.empty || items.length === 0 ? (
          <div className="qb-card text-center py-5 mx-auto" style={{ maxWidth: '640px' }}>
            <h2 className="h4 mb-2">Your cart is empty</h2>
            <p className="qb-text-muted mb-4">
              Explore local restaurants or use Smart Meal Finder to add fresh dishes to your order.
            </p>
            <div className="d-flex flex-wrap justify-content-center gap-3">
              <Link to="/restaurants" className="qb-btn qb-btn-primary text-decoration-none">
                Browse Restaurants
              </Link>
              <Link to="/meals" className="qb-btn qb-btn-outline text-decoration-none">
                Smart Meal Finder
              </Link>
            </div>
          </div>
        ) : (
          <div className="row g-4 align-items-start">
            <div className="col-12 col-lg-8">
              {warnings.length > 0 && (
                <div className="alert alert-warning rounded-4 border-warning-subtle mb-4" role="alert">
                  <h2 className="h6 fw-bold mb-2">Cart Guardian Attention Required</h2>
                  <ul className="mb-0 ps-3 small">
                    {warnings.map((warning, idx) => (
                      <li key={idx}>{warning}</li>
                    ))}
                  </ul>
                </div>
              )}

              {locationMissing && (
                <div className="alert alert-warning rounded-4 border-warning-subtle mb-4 d-flex flex-wrap align-items-center justify-content-between gap-2" role="alert">
                  <div className="small d-flex align-items-start gap-2">
                    <MapPin size={17} className="flex-shrink-0 mt-1" aria-hidden="true" />
                    <span>
                      <strong>Delivery location required:</strong> Set your 6-digit delivery PIN code
                      so Cart Guardian can verify whether {cart.restaurantName} delivers to you. You can
                      still reduce quantities, remove dishes, or clear your cart.
                    </span>
                  </div>
                  <button
                    type="button"
                    className="btn btn-sm btn-warning fw-semibold flex-shrink-0"
                    onClick={openSelector}
                  >
                    Set Delivery PIN
                  </button>
                </div>
              )}

              {locationBlocked && (
                <div className="alert alert-danger rounded-4 border-danger-subtle mb-4" role="alert">
                  <div className="d-flex flex-wrap align-items-start justify-content-between gap-2">
                    <div className="small d-flex align-items-start gap-2">
                      <AlertTriangle size={18} className="flex-shrink-0 mt-1" aria-hidden="true" />
                      <div>
                        <strong>Location Conflict — Checkout Unavailable:</strong>{' '}
                        {cart.restaurantName} does not deliver to PIN{' '}
                        <strong>{cart.deliveryPinCode}</strong>. Your {cart.itemCount} cart item(s) are
                        safely preserved. Quantity increases are blocked while incompatible.
                      </div>
                    </div>
                  </div>
                  <div className="d-flex flex-wrap gap-2 mt-3">
                    <button
                      type="button"
                      className="btn btn-sm btn-warning fw-semibold"
                      onClick={openSelector}
                    >
                      Change Delivery Location
                    </button>
                    <Link to="/restaurants" className="btn btn-sm btn-outline-dark">
                      Browse PIN {cart.deliveryPinCode} Kitchens
                    </Link>
                    {!confirmingClear && (
                      <button
                        type="button"
                        className="btn btn-sm btn-outline-danger"
                        disabled={mutating}
                        onClick={() => setConfirmingClear(true)}
                      >
                        Clear Cart
                      </button>
                    )}
                  </div>
                </div>
              )}

              {locationBlocked && Array.isArray(locationAlternatives) && locationAlternatives.length > 0 && (
                <div className="qb-card border border-warning-subtle mb-4">
                  <div className="d-flex align-items-center gap-2 mb-2">
                    <RefreshCw size={17} className="qb-text-primary" aria-hidden="true" />
                    <h2 className="h6 fw-bold mb-0">
                      Eligible Kitchens Delivering to PIN {cart.deliveryPinCode}
                    </h2>
                  </div>
                  <p className="small qb-text-muted mb-3">
                    Select any available dish below to review and confirm replacing your incompatible cart:
                  </p>
                  <div className="row g-3">
                    {locationAlternatives.map((alt) => (
                      <div key={alt.id} className="col-12 col-md-6">
                        <div className="border rounded-3 p-3 h-100 d-flex flex-column justify-content-between bg-light">
                          <div className="mb-2">
                            <div className="d-flex justify-content-between align-items-start gap-2">
                              <span className="fw-bold small">{alt.name}</span>
                              <span className="fw-bold small qb-text-primary text-nowrap">
                                {formatMoney(alt.price)}
                              </span>
                            </div>
                            <div className="small qb-text-muted">
                              {alt.restaurantName} · {alt.categoryName} · {alt.vegetarian ? 'Veg' : 'Non-Veg'}
                            </div>
                          </div>
                          <button
                            type="button"
                            className="btn btn-sm btn-warning fw-semibold w-100"
                            disabled={mutating}
                            onClick={() => addItem(alt, 1)}
                          >
                            Switch Kitchen &amp; Add
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div className="qb-card mb-4">
                <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 pb-3 mb-3 border-bottom">
                  <div>
                    <span className="small qb-text-muted d-block">Ordering from</span>
                    <Link
                      to={`/restaurants/${cart.restaurantId}`}
                      className="h5 mb-0 text-decoration-none"
                    >
                      {cart.restaurantName}
                    </Link>
                    {cart.restaurantCity && (
                      <span className="small qb-text-muted ms-2">· {cart.restaurantCity}</span>
                    )}
                  </div>

                  <span
                    className={`badge rounded-pill px-3 py-2 ${
                      cart.restaurantOpen && cart.restaurantActive
                        ? 'text-bg-success'
                        : 'text-bg-danger'
                    }`}
                  >
                    {!cart.restaurantActive
                      ? 'Unavailable'
                      : cart.restaurantOpen
                        ? 'Open'
                        : 'Closed'}
                  </span>
                </div>

                <div className="d-flex flex-column gap-3">
                  {items.map((item) => (
                    <div
                      key={item.id}
                      className={`border rounded-3 p-3 ${
                        item.valid ? 'bg-white' : 'bg-light border-danger-subtle'
                      }`}
                    >
                      <div className="row g-3 align-items-center">
                        <div className="col-12 col-sm-3 col-md-2">
                          <img
                            src={getFoodItemImage({
                              id: item.foodItemId,
                              name: item.foodName,
                              categoryName: item.categoryName,
                              imageUrl: item.imageUrl,
                            })}
                            alt={item.foodName}
                            className="rounded-3 w-100"
                            style={{ height: '76px', objectFit: 'cover' }}
                            onError={handleImageError}
                          />
                        </div>

                        <div className="col-12 col-sm-9 col-md-5">
                          <div className="d-flex flex-wrap align-items-center gap-2 mb-1">
                            <span
                              className={`badge rounded-pill ${
                                item.vegetarian ? 'text-bg-success' : 'text-bg-danger'
                              }`}
                            >
                              {item.vegetarian ? 'Veg' : 'Non-Veg'}
                            </span>
                            <span className="small qb-text-muted">{item.categoryName}</span>
                          </div>

                          <h3 className="h6 fw-bold mb-1">{item.foodName}</h3>

                          <div className="d-flex flex-wrap align-items-center gap-2 small">
                            <span className="fw-semibold qb-text-primary">
                              {formatMoney(item.unitPrice)} each
                            </span>
                            {item.priceChanged && item.previousPrice !== null && (
                              <span className="text-decoration-line-through qb-text-muted">
                                {formatMoney(item.previousPrice)}
                              </span>
                            )}
                            {item.priceChanged && (
                              <span className="badge text-bg-warning">Price Updated</span>
                            )}
                          </div>

                          {item.warning && (
                            <p className="small text-danger fw-semibold mb-0 mt-1">
                              {item.warning}
                            </p>
                          )}

                          {(() => {
                            const match = (suggestions || []).find(
                              (s) => s.cartItemId === item.id
                            )
                            if (!match || !Array.isArray(match.suggestions) || match.suggestions.length === 0) {
                              return null
                            }
                            return (
                              <div className="mt-2 p-2 rounded-3 bg-white border border-warning-subtle">
                                <p className="small fw-bold qb-text-primary mb-2">
                                  Cart Guardian Suggested Replacements:
                                </p>
                                <div className="d-flex flex-column gap-2">
                                  {match.suggestions.map((opt) => (
                                    <div
                                      key={opt.foodItemId}
                                      className="d-flex flex-wrap justify-content-between align-items-center gap-2 small border-top pt-2"
                                    >
                                      <div>
                                        <span className="fw-semibold">{opt.name}</span>{' '}
                                        <span className="qb-text-primary fw-bold">
                                          {formatMoney(opt.unitPrice)}
                                        </span>
                                        <div className="qb-text-muted">{opt.reason}</div>
                                      </div>
                                      <button
                                        type="button"
                                        className="btn btn-sm btn-warning fw-semibold"
                                        disabled={mutating}
                                        onClick={() =>
                                          replaceUnavailableItem(item.id, opt.foodItemId, opt.name)
                                        }
                                      >
                                        Swap Dish
                                      </button>
                                    </div>
                                  ))}
                                </div>
                              </div>
                            )
                          })()}
                        </div>

                        <div className="col-6 col-md-3">
                          <div className="d-inline-flex align-items-center border rounded-3 bg-light">
                            <button
                              type="button"
                              className="btn btn-sm px-2 fw-bold"
                              aria-label={`Decrease quantity for ${item.foodName}`}
                              disabled={mutating || item.quantity <= 1}
                              onClick={() => updateQuantity(item.id, item.quantity - 1)}
                            >
                              −
                            </button>
                            <span className="px-3 fw-semibold" aria-label="Quantity">
                              {item.quantity}
                            </span>
                            <button
                              type="button"
                              className="btn btn-sm px-2 fw-bold"
                              aria-label={`Increase quantity for ${item.foodName}`}
                              disabled={
                                mutating ||
                                item.quantity >= 20 ||
                                !item.valid ||
                                locationMissing ||
                                locationBlocked
                              }
                              title={
                                locationBlocked
                                  ? `Cannot increase quantity — kitchen does not deliver to PIN ${cart.deliveryPinCode}`
                                  : locationMissing
                                    ? 'Set a delivery PIN to add more units'
                                    : undefined
                              }
                              onClick={() => updateQuantity(item.id, item.quantity + 1)}
                            >
                              +
                            </button>
                          </div>
                        </div>

                        <div className="col-6 col-md-2 text-end">
                          <div className="fw-bold mb-1">{formatMoney(item.lineTotal)}</div>
                          <button
                            type="button"
                            className="btn btn-sm btn-link text-danger p-0 text-decoration-none"
                            disabled={mutating}
                            onClick={() => removeItem(item.id)}
                          >
                            Remove
                          </button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>

            <div className="col-12 col-lg-4">
              <aside className="qb-card">
                <h2 className="h5 mb-3">Order Price Summary</h2>

                <div className="d-flex justify-content-between mb-2">
                  <span className="qb-text-muted">Items ({cart.itemCount})</span>
                  <span className="fw-semibold">{formatMoney(cart.subtotal)}</span>
                </div>

                <div className="d-flex justify-content-between mb-3 pb-3 border-bottom">
                  <span className="qb-text-muted">Delivery Fee</span>
                  <span className="fw-semibold">
                    {Number(cart.deliveryFee) > 0 ? formatMoney(cart.deliveryFee) : 'Free'}
                  </span>
                </div>

                <div className="d-flex justify-content-between align-items-center mb-4">
                  <span className="fw-bold fs-5">Total Amount</span>
                  <span className="fw-bold fs-5 qb-text-primary">
                    {formatMoney(cart.totalAmount)}
                  </span>
                </div>

                {!cart.checkoutReady && (
                  <p className="small text-danger mb-3">
                    Resolve the Cart Guardian warnings above (remove unavailable items or choose
                    an open kitchen) before proceeding to checkout.
                  </p>
                )}

                {cart.checkoutReady && !locationMissing && !locationBlocked ? (
                  <Link
                    to="/checkout"
                    className="qb-btn qb-btn-primary w-100 mb-2 text-decoration-none text-center"
                  >
                    Proceed to Checkout
                  </Link>
                ) : (
                  <Button type="button" variant="primary" className="w-100 mb-2" disabled>
                    Proceed to Checkout
                  </Button>
                )}
                <p className="small qb-text-muted text-center mb-3">
                  Choose a saved delivery address, apply coupons, and place COD or simulated UPI orders.
                </p>

                <Link
                  to={`/restaurants/${cart.restaurantId}`}
                  className="qb-btn qb-btn-outline w-100 text-decoration-none"
                >
                  Add More Items
                </Link>
              </aside>
            </div>
          </div>
        )}
      </div>
    </main>
  )
}

export default CartPage
