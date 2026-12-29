import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  AlertTriangle,
  CheckCircle2,
  CreditCard,
  MapPin,
  ShieldCheck,
  Tag,
  Truck,
  Wallet,
} from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import {
  createCheckoutRequestId,
  getAvailableCoupons,
  placeOrder,
  previewCheckout,
} from '../../api/checkoutApi'
import { getSavedAddresses } from '../../api/profileApi'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

function formatMoney(value) {
  return `₹${Number(value || 0).toFixed(2)}`
}

function extractError(error, fallback) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.error ||
    error?.message ||
    fallback
  )
}

function CheckoutPage() {
  const navigate = useNavigate()
  const { cart, loading: cartLoading, refreshCart } = useCart()
  const { location, openSelector } = useDeliveryLocation()

  const [addresses, setAddresses] = useState([])
  const [addressesLoading, setAddressesLoading] = useState(true)
  const [selectedAddressId, setSelectedAddressId] = useState(null)

  const [preview, setPreview] = useState(null)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [coupons, setCoupons] = useState([])
  const [couponCode, setCouponCode] = useState('')
  const [couponDraft, setCouponDraft] = useState('')

  const [cookingInstructions, setCookingInstructions] = useState('')
  const [deliveryInstructions, setDeliveryInstructions] = useState('')
  const [paymentMethod, setPaymentMethod] = useState('COD')

  const [submitting, setSubmitting] = useState(false)
  const [reviewOpen, setReviewOpen] = useState(false)
  const [gatewayOpen, setGatewayOpen] = useState(false)
  const [alert, setAlert] = useState({ type: '', message: '' })
  const checkoutRequestIdRef = useRef(createCheckoutRequestId())
  const previewSeqRef = useRef(0)

  const loadAddresses = useCallback(async () => {
    setAddressesLoading(true)
    try {
      const response = await getSavedAddresses()
      const list = Array.isArray(response?.data) ? response.data : []
      setAddresses(list)

      const preferred =
        list.find((a) => a.id === location?.addressId && a.deliveryComplete) ||
        list.find((a) => a.defaultAddress && a.deliveryComplete) ||
        list.find((a) => a.deliveryComplete) ||
        null
      setSelectedAddressId((current) => {
        if (current && list.some((a) => a.id === current && a.deliveryComplete)) {
          return current
        }
        return preferred?.id ?? null
      })
    } catch (error) {
      setAlert({
        type: 'error',
        message: extractError(error, 'Unable to load saved delivery addresses.'),
      })
    } finally {
      setAddressesLoading(false)
    }
  }, [location?.addressId])

  const runPreview = useCallback(
    async (addressId, coupon) => {
      if (!addressId && !location?.pinCode) {
        setPreview(null)
        return
      }
      const seq = ++previewSeqRef.current
      setPreviewLoading(true)
      try {
        const response = await previewCheckout({
          deliveryAddressId: addressId || null,
          deliveryPinCode: location?.pinCode || null,
          couponCode: coupon || null,
        })
        if (seq !== previewSeqRef.current) return
        if (response?.success) {
          setPreview(response.data)
        }
      } catch (error) {
        if (seq !== previewSeqRef.current) return
        setPreview(null)
        setAlert({
          type: 'error',
          message: extractError(error, 'Unable to calculate checkout totals.'),
        })
      } finally {
        if (seq === previewSeqRef.current) {
          setPreviewLoading(false)
        }
      }
    },
    [location?.pinCode]
  )

  useEffect(() => {
    loadAddresses()
  }, [loadAddresses])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const response = await getAvailableCoupons()
        if (!cancelled && response?.success) {
          setCoupons(Array.isArray(response.data) ? response.data : [])
        }
      } catch {
        if (!cancelled) setCoupons([])
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (cartLoading || cart?.empty) return
    runPreview(selectedAddressId, couponCode)
  }, [cartLoading, cart?.empty, selectedAddressId, couponCode, runPreview])

  function applyCoupon() {
    const next = couponDraft.trim().toUpperCase()
    setCouponCode(next)
    setAlert({ type: '', message: '' })
  }

  function clearCoupon() {
    setCouponDraft('')
    setCouponCode('')
  }

  function validateBeforePlace() {
    if (!selectedAddressId) {
      setAlert({
        type: 'error',
        message: 'Select a complete saved delivery address before placing your order.',
      })
      return false
    }
    if (preview && !preview.checkoutReady) {
      setAlert({
        type: 'error',
        message: preview.warnings?.[0] || 'Resolve checkout warnings before placing your order.',
      })
      return false
    }
    return true
  }

  function handleReviewRequest(event) {
    event.preventDefault()
    if (submitting) return
    if (!validateBeforePlace()) return
    setAlert({ type: '', message: '' })
    setReviewOpen(true)
  }

  function confirmReviewedOrder() {
    if (paymentMethod === 'SIMULATED_UPI') {
      setReviewOpen(false)
      setGatewayOpen(true)
      return
    }
    submitOrder('SUCCESS')
  }

  async function submitOrder(outcome) {
    if (submitting) return
    if (!validateBeforePlace()) {
      setReviewOpen(false)
      setGatewayOpen(false)
      return
    }

    setSubmitting(true)
    setAlert({ type: '', message: '' })

    try {
      const response = await placeOrder({
        checkoutRequestId: checkoutRequestIdRef.current,
        deliveryAddressId: selectedAddressId,
        deliveryPinCode: location?.pinCode || preview?.deliveryPinCode || null,
        paymentMethod,
        simulateOutcome: paymentMethod === 'SIMULATED_UPI' ? outcome : 'SUCCESS',
        couponCode: couponCode || null,
        cookingInstructions: cookingInstructions.trim() || null,
        deliveryInstructions: deliveryInstructions.trim() || null,
      })

      const order = response?.data
      if (!order?.id) {
        throw new Error(response?.message || 'Order placement failed')
      }

      await refreshCart()

      if (order.paymentActionRequired) {
        navigate(`/orders/${order.id}`, {
          replace: true,
          state: {
            paymentRecovery: true,
            message:
              response.message ||
              'Simulated UPI payment failed. Retry payment or cancel this attempt — your cart was preserved.',
          },
        })
        return
      }

      navigate(`/orders/${order.id}/confirmation`, {
        replace: true,
        state: { order, message: response.message },
      })
    } catch (error) {
      const status = error?.response?.status
      const code = error?.response?.data?.data?.code || error?.response?.data?.code
      if (status === 409 && code === 'IDEMPOTENCY_KEY_CONFLICT') {
        checkoutRequestIdRef.current = createCheckoutRequestId()
      }
      // Keep the same checkout request ID when the result is unknown so a retry
      // replays the original order instead of creating a second one.
      setReviewOpen(false)
      setGatewayOpen(false)
      setAlert({
        type: 'error',
        message: !error?.response
          ? 'We could not confirm whether the order was placed. Use the same checkout and try again — a successful retry will not create a duplicate order.'
          : extractError(error, 'Unable to place your order. Please try again.'),
      })
    } finally {
      setSubmitting(false)
    }
  }

  if (cartLoading || addressesLoading) {
    return (
      <main className="qb-page qb-section">
        <div className="container py-5 text-center">
          <LoadingSpinner label="Preparing checkout…" />
        </div>
      </main>
    )
  }

  if (cart?.empty) {
    return (
      <main className="qb-page qb-section">
        <div className="container">
          <div className="qb-card text-center py-5 px-3">
            <h1 className="h3 fw-bold mb-2">Your cart is empty</h1>
            <p className="qb-text-muted mb-4">
              Add dishes from a serviceable kitchen before starting checkout.
            </p>
            <Link to="/restaurants" className="qb-btn qb-btn-primary text-decoration-none">
              Browse Restaurants
            </Link>
          </div>
        </div>
      </main>
    )
  }

  const completeAddresses = addresses.filter((a) => a.deliveryComplete)
  const incompleteAddresses = addresses.filter((a) => !a.deliveryComplete)
  const warnings = Array.isArray(preview?.warnings) ? preview.warnings : []
  const items = Array.isArray(preview?.items) ? preview.items : Array.isArray(cart?.items) ? cart.items : []
  const canSubmit =
    Boolean(selectedAddressId) &&
    Boolean(preview?.checkoutReady) &&
    !submitting &&
    !previewLoading

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">SECURE CHECKOUT</p>
            <h1 className="display-6 fw-bold mb-1">Review &amp; Place Order</h1>
            <p className="qb-text-muted mb-0">
              Server-calculated totals, PIN serviceability, and simulated payment recovery.
            </p>
          </div>
          <Link to="/cart" className="btn btn-outline-dark">
            Back to Cart
          </Link>
        </div>

        {alert.message && (
          <div className="mb-3">
            <AlertMessage type={alert.type} message={alert.message} />
          </div>
        )}

        <form onSubmit={handleReviewRequest}>
          <div className="row g-4">
            <div className="col-12 col-lg-8">
              <section className="qb-card mb-4" aria-labelledby="deliveryAddressHeading">
                <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                  <h2 id="deliveryAddressHeading" className="h5 mb-0 d-flex align-items-center gap-2">
                    <MapPin size={18} aria-hidden="true" />
                    Delivery Address
                  </h2>
                  <Link to="/profile" className="small text-decoration-none">
                    Manage addresses
                  </Link>
                </div>

                {completeAddresses.length === 0 ? (
                  <div className="alert alert-warning mb-0 d-flex flex-wrap align-items-center justify-content-between gap-2">
                    <span>
                      Save a complete delivery address with a valid 6-digit PIN before checkout.
                    </span>
                    <Link to="/profile" className="btn btn-sm btn-warning fw-semibold">
                      Add Address
                    </Link>
                  </div>
                ) : (
                  <div className="d-grid gap-2">
                    {completeAddresses.map((addr) => {
                      const selected = selectedAddressId === addr.id
                      return (
                        <label
                          key={addr.id}
                          className={`border rounded-4 p-3 mb-0 ${
                            selected ? 'border-warning bg-warning-subtle' : 'bg-white'
                          }`}
                          style={{ cursor: 'pointer' }}
                        >
                          <div className="d-flex gap-3">
                            <input
                              type="radio"
                              className="form-check-input mt-1"
                              name="deliveryAddress"
                              value={addr.id}
                              checked={selected}
                              onChange={() => setSelectedAddressId(addr.id)}
                            />
                            <div>
                              <div className="fw-semibold">
                                {addr.label}
                                {addr.defaultAddress ? (
                                  <span className="badge text-bg-light border ms-2">Default</span>
                                ) : null}
                              </div>
                              <div className="small">
                                {addr.recipientName} · {addr.phone}
                              </div>
                              <div className="small qb-text-muted">
                                {addr.addressLine}
                                {addr.landmark ? `, ${addr.landmark}` : ''}
                                {addr.city ? `, ${addr.city}` : ''} · PIN {addr.pinCode}
                              </div>
                            </div>
                          </div>
                        </label>
                      )
                    })}
                  </div>
                )}

                {incompleteAddresses.length > 0 && (
                  <p className="small text-danger mt-3 mb-0">
                    {incompleteAddresses.length} saved address
                    {incompleteAddresses.length > 1 ? 'es are' : ' is'} incomplete and blocked from
                    checkout until a valid PIN is added in Profile.
                  </p>
                )}

                {preview && selectedAddressId && !preview.locationServiceable && (
                  <div className="alert alert-danger mt-3 mb-0 d-flex align-items-start gap-2">
                    <AlertTriangle size={18} className="mt-1 flex-shrink-0" aria-hidden="true" />
                    <div>
                      <strong>Outside delivery area.</strong>{' '}
                      {preview.restaurantName} does not deliver to PIN {preview.deliveryPinCode}.
                      <button
                        type="button"
                        className="btn btn-link btn-sm p-0 ms-1 align-baseline"
                        onClick={openSelector}
                      >
                        Change active PIN
                      </button>
                    </div>
                  </div>
                )}
              </section>

              <section className="qb-card mb-4" aria-labelledby="orderItemsHeading">
                <h2 id="orderItemsHeading" className="h5 mb-3">
                  Order from {preview?.restaurantName || cart.restaurantName}
                </h2>
                <div className="d-grid gap-3">
                  {items.map((item) => (
                    <div
                      key={item.id || item.foodItemId}
                      className="d-flex justify-content-between gap-3 border-bottom pb-2"
                    >
                      <div>
                        <div className="fw-semibold">
                          {item.foodName || item.foodNameSnapshot}
                          {!item.valid && item.warning ? (
                            <span className="badge text-bg-danger ms-2">Issue</span>
                          ) : null}
                        </div>
                        <div className="small qb-text-muted">
                          {formatMoney(item.unitPrice || item.unitPriceSnapshot)} × {item.quantity}
                        </div>
                        {item.warning && (
                          <div className="small text-danger">{item.warning}</div>
                        )}
                      </div>
                      <div className="fw-semibold">{formatMoney(item.lineTotal)}</div>
                    </div>
                  ))}
                </div>
              </section>

              <section className="qb-card mb-4" aria-labelledby="instructionsHeading">
                <h2 id="instructionsHeading" className="h5 mb-3">
                  Cooking &amp; Delivery Notes
                </h2>
                <div className="mb-3">
                  <label htmlFor="cookingInstructions" className="qb-label">
                    Cooking instructions (optional)
                  </label>
                  <textarea
                    id="cookingInstructions"
                    className="form-control"
                    rows={2}
                    maxLength={300}
                    value={cookingInstructions}
                    onChange={(e) => setCookingInstructions(e.target.value)}
                    placeholder="Example: less spicy, no onion"
                  />
                  <div className="form-text">{cookingInstructions.length}/300</div>
                </div>
                <div>
                  <label htmlFor="deliveryInstructions" className="qb-label">
                    Delivery instructions (optional)
                  </label>
                  <textarea
                    id="deliveryInstructions"
                    className="form-control"
                    rows={2}
                    maxLength={300}
                    value={deliveryInstructions}
                    onChange={(e) => setDeliveryInstructions(e.target.value)}
                    placeholder="Example: ring the bell, leave at gate"
                  />
                  <div className="form-text">{deliveryInstructions.length}/300</div>
                </div>
              </section>

              <section className="qb-card mb-4" aria-labelledby="paymentHeading">
                <h2 id="paymentHeading" className="h5 mb-3 d-flex align-items-center gap-2">
                  <Wallet size={18} aria-hidden="true" />
                  Payment Method
                </h2>

                <div className="d-grid gap-2 mb-3">
                  <label
                    className={`border rounded-4 p-3 mb-0 ${
                      paymentMethod === 'COD' ? 'border-warning bg-warning-subtle' : ''
                    }`}
                    style={{ cursor: 'pointer' }}
                  >
                    <div className="d-flex gap-3 align-items-start">
                      <input
                        type="radio"
                        className="form-check-input mt-1"
                        name="paymentMethod"
                        value="COD"
                        checked={paymentMethod === 'COD'}
                        onChange={() => setPaymentMethod('COD')}
                      />
                      <div>
                        <div className="fw-semibold d-flex align-items-center gap-2">
                          <Truck size={16} aria-hidden="true" />
                          Cash on Delivery
                        </div>
                        <div className="small qb-text-muted">
                          Pay the delivery partner when your order arrives. Order goes to the kitchen
                          immediately.
                        </div>
                      </div>
                    </div>
                  </label>

                  <label
                    className={`border rounded-4 p-3 mb-0 ${
                      paymentMethod === 'SIMULATED_UPI' ? 'border-warning bg-warning-subtle' : ''
                    }`}
                    style={{ cursor: 'pointer' }}
                  >
                    <div className="d-flex gap-3 align-items-start">
                      <input
                        type="radio"
                        className="form-check-input mt-1"
                        name="paymentMethod"
                        value="SIMULATED_UPI"
                        checked={paymentMethod === 'SIMULATED_UPI'}
                        onChange={() => setPaymentMethod('SIMULATED_UPI')}
                      />
                      <div>
                        <div className="fw-semibold d-flex align-items-center gap-2">
                          <CreditCard size={16} aria-hidden="true" />
                          Online Payment — Demo
                        </div>
                        <div className="small qb-text-muted">
                          A practice payment screen only. No bank account is charged.
                        </div>
                      </div>
                    </div>
                  </label>
                </div>

                {paymentMethod === 'SIMULATED_UPI' && (
                  <p className="small qb-text-muted mb-0">
                    Demo online payment does not deduct real money. You will confirm the order,
                    then choose a successful or declined demo payment.
                  </p>
                )}
              </section>
            </div>

            <div className="col-12 col-lg-4">
              <aside className="qb-card sticky-lg-top" style={{ top: '1rem' }}>
                <h2 className="h5 mb-3">Price Summary</h2>

                <div className="d-flex justify-content-between mb-2">
                  <span className="qb-text-muted">Items</span>
                  <span className="fw-semibold">
                    {formatMoney(preview?.subtotalAmount ?? cart.subtotal)}
                  </span>
                </div>
                <div className="d-flex justify-content-between mb-2">
                  <span className="qb-text-muted">Delivery</span>
                  <span className="fw-semibold">
                    {Number(preview?.deliveryFeeAmount ?? cart.deliveryFee) > 0
                      ? formatMoney(preview?.deliveryFeeAmount ?? cart.deliveryFee)
                      : 'Free'}
                  </span>
                </div>
                <div className="d-flex justify-content-between mb-3 pb-3 border-bottom">
                  <span className="qb-text-muted">Discount</span>
                  <span className="fw-semibold text-success">
                    −{formatMoney(preview?.discountAmount || 0)}
                  </span>
                </div>
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <span className="fw-bold fs-5">Total</span>
                  <span className="fw-bold fs-5 qb-text-primary">
                    {formatMoney(preview?.totalAmount ?? cart.totalAmount)}
                  </span>
                </div>

                <div className="mb-3">
                  <label htmlFor="couponInput" className="qb-label d-flex align-items-center gap-1">
                    <Tag size={14} aria-hidden="true" />
                    Coupon code
                  </label>
                  <div className="input-group">
                    <input
                      id="couponInput"
                      className="form-control"
                      value={couponDraft}
                      onChange={(e) => setCouponDraft(e.target.value.toUpperCase())}
                      placeholder="Enter code"
                      maxLength={40}
                      disabled={submitting}
                    />
                    <button
                      type="button"
                      className="btn btn-outline-dark"
                      onClick={applyCoupon}
                      disabled={submitting || !couponDraft.trim()}
                    >
                      Apply
                    </button>
                  </div>
                  {couponCode && (
                    <div className="d-flex justify-content-between align-items-center mt-2">
                      <span className="small">
                        Applied: <strong>{couponCode}</strong>
                        {preview?.couponMessage ? ` — ${preview.couponMessage}` : ''}
                      </span>
                      <button
                        type="button"
                        className="btn btn-link btn-sm text-danger p-0"
                        onClick={clearCoupon}
                      >
                        Remove
                      </button>
                    </div>
                  )}
                  {coupons.length > 0 && (
                    <div className="mt-2 d-flex flex-wrap gap-1">
                      {coupons.slice(0, 4).map((c) => (
                        <button
                          key={c.code}
                          type="button"
                          className="btn btn-sm btn-outline-secondary"
                          disabled={!c.eligibleForSubtotal || submitting}
                          onClick={() => {
                            setCouponDraft(c.code)
                            setCouponCode(c.code)
                          }}
                          title={c.description || c.code}
                        >
                          {c.code}
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                {warnings.length > 0 && (
                  <div className="alert alert-warning small py-2">
                    <ul className="mb-0 ps-3">
                      {warnings.map((w) => (
                        <li key={w}>{w}</li>
                      ))}
                    </ul>
                  </div>
                )}

                <div className="small qb-text-muted mb-3 d-flex align-items-start gap-2">
                  <ShieldCheck size={16} className="mt-1 flex-shrink-0" aria-hidden="true" />
                  <span>
                    Totals are calculated on the server. Duplicate submissions reuse the same
                    checkout request ID safely.
                  </span>
                </div>

                <Button
                  type="submit"
                  variant="primary"
                  className="w-100"
                  loading={submitting}
                  disabled={!canSubmit}
                >
                  Review Order
                </Button>

                {previewLoading && (
                  <p className="small text-center qb-text-muted mt-2 mb-0">
                    Recalculating server totals…
                  </p>
                )}
                {preview?.checkoutReady && (
                  <p className="small text-success text-center mt-2 mb-0 d-flex justify-content-center align-items-center gap-1">
                    <CheckCircle2 size={14} aria-hidden="true" />
                    Ready to place order
                  </p>
                )}
              </aside>
            </div>
          </div>
        </form>

        {reviewOpen && (
          <div className="modal d-block" role="dialog" aria-modal="true" aria-labelledby="reviewOrderTitle" style={{ background: 'rgba(15, 23, 42, 0.45)' }}>
            <div className="modal-dialog modal-dialog-centered modal-dialog-scrollable">
              <div className="modal-content rounded-4 border-0">
                <div className="modal-header border-0 pb-0">
                  <h2 id="reviewOrderTitle" className="modal-title h5 fw-bold">Confirm your order</h2>
                  <button type="button" className="btn-close" aria-label="Close review" disabled={submitting} onClick={() => setReviewOpen(false)} />
                </div>
                <div className="modal-body">
                  <p className="fw-semibold mb-1">{preview?.restaurantName || cart.restaurantName}</p>
                  <p className="small qb-text-muted mb-3">
                    {preview?.deliveryName} · {preview?.deliveryAddressLine} · PIN {preview?.deliveryPinCode}
                  </p>
                  <ul className="list-unstyled small mb-3">
                    {items.map((item) => (
                      <li key={item.id || item.foodItemId} className="d-flex justify-content-between gap-2 mb-1">
                        <span>{item.foodName || item.foodNameSnapshot} × {item.quantity}</span>
                        <span>{formatMoney(item.lineTotal)}</span>
                      </li>
                    ))}
                  </ul>
                  <div className="small d-flex justify-content-between"><span>Delivery</span><span>{formatMoney(preview?.deliveryFeeAmount)}</span></div>
                  <div className="small d-flex justify-content-between"><span>Discount</span><span>−{formatMoney(preview?.discountAmount || 0)}</span></div>
                  <div className="d-flex justify-content-between fw-bold mt-2"><span>Payable</span><span className="qb-text-primary">{formatMoney(preview?.totalAmount)}</span></div>
                  <p className="small mt-3 mb-0">
                    Payment: {paymentMethod === 'COD' ? 'Cash on Delivery' : 'Online Payment — Demo (no real money)'}
                  </p>
                </div>
                <div className="modal-footer border-0">
                  <button type="button" className="btn btn-outline-dark" disabled={submitting} onClick={() => setReviewOpen(false)}>Edit details</button>
                  <Button type="button" variant="primary" loading={submitting} onClick={confirmReviewedOrder}>
                    {paymentMethod === 'COD' ? 'Place order' : 'Continue to demo payment'}
                  </Button>
                </div>
              </div>
            </div>
          </div>
        )}

        {gatewayOpen && (
          <div className="modal d-block" role="dialog" aria-modal="true" aria-labelledby="demoPayTitle" style={{ background: 'rgba(15, 23, 42, 0.45)' }}>
            <div className="modal-dialog modal-dialog-centered">
              <div className="modal-content rounded-4 border-0">
                <div className="modal-header border-0 pb-0">
                  <h2 id="demoPayTitle" className="modal-title h5 fw-bold">Demo payment</h2>
                  <button type="button" className="btn-close" aria-label="Close demo payment" disabled={submitting} onClick={() => setGatewayOpen(false)} />
                </div>
                <div className="modal-body">
                  <p className="mb-2">Pay <strong>{formatMoney(preview?.totalAmount)}</strong> to {preview?.restaurantName || cart.restaurantName}.</p>
                  <p className="small qb-text-muted mb-0">This is a practice payment. QuickBite will not charge a bank account or UPI app.</p>
                </div>
                <div className="modal-footer border-0 d-flex flex-wrap gap-2">
                  <button type="button" className="btn btn-outline-dark" disabled={submitting} onClick={() => { setGatewayOpen(false); setReviewOpen(true) }}>Back</button>
                  <button type="button" className="btn btn-outline-danger" disabled={submitting} onClick={() => submitOrder('FAILURE')}>Decline demo payment</button>
                  <Button type="button" variant="primary" loading={submitting} onClick={() => submitOrder('SUCCESS')}>Pay {formatMoney(preview?.totalAmount)}</Button>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </main>
  )
}

export default CheckoutPage
