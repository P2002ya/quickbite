import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import {
  AlertTriangle,
  Ban,
  CreditCard,
  RefreshCw,
  ShieldAlert,
} from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import {
  cancelUnpaidOrder,
  cancelBeforeAcceptance,
  getOrderReceipt,
  retryOrderPayment,
} from '../../api/checkoutApi'
import useCart from '../../hooks/useCart'
import { orderStatusLabel, paymentMethodLabel, paymentStatusLabel } from '../../utils/orderLabels'

function formatMoney(value) {
  return `₹${Number(value || 0).toFixed(2)}`
}

function formatDate(value) {
  if (!value) return '—'
  try {
    return new Date(value).toLocaleString()
  } catch {
    return String(value)
  }
}

function extractError(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

function OrderReceiptPage() {
  const { orderId } = useParams()
  const location = useLocation()
  const { refreshCart } = useCart()

  const [order, setOrder] = useState(null)
  const [loading, setLoading] = useState(true)
  const [acting, setActing] = useState(false)
  const [simulateOutcome, setSimulateOutcome] = useState('SUCCESS')
  const [alert, setAlert] = useState({
    type: location.state?.paymentRecovery ? 'warning' : '',
    message: location.state?.message || '',
  })
  const [liveState, setLiveState] = useState('connecting')
  const [cancelConfirm, setCancelConfirm] = useState(false)
  const seenEventIds = useRef(new Set())

  const loadReceipt = useCallback(async (silent = false) => {
    if (!silent) setLoading(true)
    try {
      const response = await getOrderReceipt(orderId)
      if (response?.success && response.data) {
        setOrder(response.data)
      } else {
        setOrder(null)
        setAlert({ type: 'error', message: response?.message || 'Order not found' })
      }
    } catch (error) {
      setOrder(null)
      setAlert({
        type: 'error',
        message: extractError(error, 'Unable to load order receipt.'),
      })
    } finally {
      if (!silent) setLoading(false)
    }
  }, [orderId])

  useEffect(() => {
    loadReceipt()
  }, [loadReceipt])

  useEffect(() => {
    let eventSource
    let fallbackInterval
    const startFallback = () => {
      if (fallbackInterval) return
      setLiveState('polling')
      fallbackInterval = window.setInterval(() => loadReceipt(true), 10000)
    }
    const handleStatus = (event) => {
      try {
        const payload = JSON.parse(event.data)
        if (seenEventIds.current.has(payload.eventId)) return
        seenEventIds.current.add(payload.eventId)
        setOrder((current) => current ? {
          ...current,
          status: payload.status,
          updatedAt: payload.updatedAt,
        } : current)
        loadReceipt(true)
      } catch {
        startFallback()
      }
    }
    eventSource = new EventSource(
      `http://localhost:8080/api/orders/${orderId}/events`,
      { withCredentials: true }
    )
    eventSource.addEventListener('order-status', handleStatus)
    eventSource.onopen = () => {
      setLiveState('live')
      if (fallbackInterval) {
        window.clearInterval(fallbackInterval)
        fallbackInterval = null
      }
    }
    eventSource.onerror = startFallback
    return () => {
      eventSource.close()
      if (fallbackInterval) window.clearInterval(fallbackInterval)
    }
  }, [orderId, loadReceipt])

  async function handleRetry() {
    if (acting || !order) return
    setActing(true)
    setAlert({ type: '', message: '' })
    try {
      const response = await retryOrderPayment(order.id, { simulateOutcome })
      if (response?.success && response.data) {
        setOrder(response.data)
        await refreshCart()
        setAlert({
          type: response.data.paymentActionRequired ? 'warning' : 'success',
          message: response.message || 'Payment status updated.',
        })
      }
    } catch (error) {
      setAlert({
        type: 'error',
        message: extractError(error, 'Payment retry failed.'),
      })
    } finally {
      setActing(false)
    }
  }

  async function handleCancel() {
    if (acting || !order) return
    setActing(true)
    setAlert({ type: '', message: '' })
    try {
      const response = await cancelUnpaidOrder(order.id)
      if (response?.success && response.data) {
        setOrder(response.data)
        await refreshCart()
        setAlert({
          type: 'success',
          message: response.message || 'Unpaid attempt cancelled. Cart preserved.',
        })
      }

    } catch (error) {
      setAlert({
        type: 'error',
        message: extractError(error, 'Unable to cancel unpaid order.'),
      })
    } finally {
      setActing(false)
    }

  }

  async function handleCancelBeforeAcceptance() {
    if (acting || !order) return
    setActing(true)
    setCancelConfirm(false)
    setAlert({ type: '', message: '' })
    try {
      const response = await cancelBeforeAcceptance(order.id)
      if (response?.success && response.data) {
        setOrder(response.data)
        setAlert({
          type: 'success',
          message: response.message || 'Order cancelled before restaurant acceptance.',
        })
      }
    } catch (error) {
      setAlert({
        type: 'error',
        message: extractError(error, 'Unable to cancel order.'),
      })
    } finally {
      setActing(false)
    }
  }

  if (loading) {
    return (
      <main className="qb-page qb-section">
        <div className="container py-5 text-center">
          <LoadingSpinner label="Loading receipt…" />
        </div>
      </main>
    )
  }

  if (!order) {
    return (
      <main className="qb-page qb-section">
        <div className="container">
          {alert.message && <AlertMessage type={alert.type || 'error'} message={alert.message} />}
          <Link to="/orders" className="btn btn-outline-dark mt-3">
            Back to Orders
          </Link>
        </div>
      </main>
    )
  }

  const items = Array.isArray(order.items) ? order.items : []
  const history = Array.isArray(order.statusHistory) ? order.statusHistory : []

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">ORDER RECEIPT</p>
            <h1 className="display-6 fw-bold mb-1">
              #{order.id} · {order.restaurantName}
            </h1>
            <p className="qb-text-muted mb-0">Placed {formatDate(order.createdAt)}</p>
          </div>
          <div className="d-flex flex-wrap gap-2">
            <Button type="button" variant="outline" onClick={loadReceipt} disabled={acting}>
              <RefreshCw size={15} className="me-1" aria-hidden="true" />
              Refresh
            </Button>
            <Link to="/orders" className="btn btn-outline-dark">
              All Orders
            </Link>
          </div>
        </div>

        {alert.message && (
          <div className="mb-3">
            <AlertMessage type={alert.type || 'info'} message={alert.message} />
          </div>
        )}

        <div className="small qb-text-muted mb-3">
          Live updates: {liveState === 'live' ? 'Connected' : liveState === 'polling' ? 'Polling fallback active' : 'Connecting'}
        </div>

        {order.paymentActionRequired && (
          <section className="qb-card mb-4 border border-warning">
            <div className="d-flex align-items-start gap-2 mb-3">
              <ShieldAlert className="text-warning flex-shrink-0 mt-1" size={20} aria-hidden="true" />
              <div>
                <h2 className="h5 mb-1">Demo payment was declined</h2>
                <p className="small qb-text-muted mb-0">
                  No money was taken. Try the demo payment again or cancel this attempt. Your cart is still available.
                </p>
              </div>
            </div>

            <div className="d-flex flex-wrap gap-3 mb-3">
              <label className="form-check mb-0">
                <input
                  type="radio"
                  className="form-check-input"
                  checked={simulateOutcome === 'SUCCESS'}
                  onChange={() => setSimulateOutcome('SUCCESS')}
                  disabled={acting}
                />
                <span className="form-check-label ms-1">Complete demo payment</span>
              </label>
              <label className="form-check mb-0">
                <input
                  type="radio"
                  className="form-check-input"
                  checked={simulateOutcome === 'FAILURE'}
                  onChange={() => setSimulateOutcome('FAILURE')}
                  disabled={acting}
                />
                <span className="form-check-label ms-1">Decline again</span>
              </label>
            </div>

            <div className="d-flex flex-wrap gap-2">
              <Button
                type="button"
                variant="primary"
                loading={acting}
                onClick={handleRetry}
              >
                <CreditCard size={15} className="me-1" aria-hidden="true" />
                Retry demo payment
              </Button>
              <Button
                type="button"
                variant="outline"
                disabled={acting}
                onClick={handleCancel}
              >
                <Ban size={15} className="me-1" aria-hidden="true" />
                Cancel this attempt
              </Button>
            </div>
          </section>
        )}

        {order.status === 'PLACED'
          && (order.paymentMethod === 'COD' || order.paymentStatus === 'SIMULATED_PAID') && (
          <section className="qb-card mb-4 border border-danger-subtle">
            <h2 className="h5 mb-2">Cancel before restaurant acceptance</h2>
            <p className="small qb-text-muted mb-3">
              Cancellation is available while the order is still incoming. Paid demo orders receive a simulated reversal reference; no real money is refunded.
            </p>
            <Button type="button" variant="outline" disabled={acting} onClick={() => setCancelConfirm(true)}>
              Cancel order
            </Button>
          </section>
        )}

        {cancelConfirm && (
          <div className="modal d-block" role="dialog" aria-modal="true" aria-labelledby="cancelBeforeAcceptanceTitle" style={{ background: 'rgba(15,23,42,.55)' }}>
            <div className="modal-dialog modal-dialog-centered">
              <div className="modal-content">
                <div className="modal-header">
                  <h2 id="cancelBeforeAcceptanceTitle" className="modal-title h5">Cancel order #{order.id}?</h2>
                </div>
                <div className="modal-body">
                  <p className="mb-2">The restaurant has not accepted this order yet.</p>
                  <p className="small qb-text-muted mb-0">
                    Coupon eligibility will be restored. Paid demo orders receive a simulated reversal reference; no real refund is created.
                  </p>
                </div>
                <div className="modal-footer">
                  <Button type="button" variant="outline" disabled={acting} onClick={() => setCancelConfirm(false)}>Keep order</Button>
                  <Button type="button" disabled={acting} onClick={handleCancelBeforeAcceptance}>Confirm cancellation</Button>
                </div>
              </div>
            </div>
          </div>
        )}

        <div className="row g-4">
          <div className="col-12 col-lg-7">
            <section className="qb-card mb-4">
              <h2 className="h5 mb-3">Items</h2>
              {items.length === 0 ? (
                <p className="qb-text-muted mb-0">No line items on this receipt.</p>
              ) : (
                items.map((item) => (
                  <div
                    key={item.id}
                    className="d-flex justify-content-between gap-3 border-bottom py-2"
                  >
                    <div>
                      <div className="fw-semibold">{item.foodNameSnapshot}</div>
                      <div className="small qb-text-muted">
                        {formatMoney(item.unitPriceSnapshot)} × {item.quantity}
                      </div>
                    </div>
                    <div className="fw-semibold">{formatMoney(item.lineTotal)}</div>
                  </div>
                ))
              )}
            </section>

            <section className="qb-card">
              <h2 className="h5 mb-3">Status History</h2>
              {history.length === 0 ? (
                <p className="qb-text-muted mb-0">No status events recorded yet.</p>
              ) : (
                <ol className="mb-0 ps-3">
                  {history.map((entry, index) => (
                    <li key={`${entry.createdAt}-${index}`} className="mb-2">
                      <div className="fw-semibold small">
                        {entry.fromStatus
                          ? `${orderStatusLabel(entry.fromStatus)} → ${orderStatusLabel(entry.toStatus)}`
                          : orderStatusLabel(entry.toStatus)}
                      </div>
                      <div className="small qb-text-muted">{formatDate(entry.createdAt)}</div>
                      {entry.note && <div className="small">{entry.note}</div>}
                    </li>
                  ))}
                </ol>
              )}
            </section>
          </div>

          <div className="col-12 col-lg-5">
            <aside className="qb-card mb-4">
              <h2 className="h5 mb-1">Payment &amp; Totals</h2>
              <p className="small qb-text-muted mb-3">{orderStatusLabel(order.status)}</p>
              <div className="d-flex justify-content-between mb-2">
                <span className="qb-text-muted">Subtotal</span>
                <span>{formatMoney(order.subtotalAmount)}</span>
              </div>
              <div className="d-flex justify-content-between mb-2">
                <span className="qb-text-muted">Delivery</span>
                <span>{formatMoney(order.deliveryFeeSnapshot)}</span>
              </div>
              <div className="d-flex justify-content-between mb-2">
                <span className="qb-text-muted">
                  Discount{order.couponCodeSnapshot ? ` (${order.couponCodeSnapshot})` : ''}
                </span>
                <span className="text-success">−{formatMoney(order.discountAmount)}</span>
              </div>
              <div className="d-flex justify-content-between border-top pt-3 mb-3">
                <span className="fw-bold">Total</span>
                <span className="fw-bold qb-text-primary">{formatMoney(order.totalAmount)}</span>
              </div>

              <div className="small mb-2">
                <span className="qb-text-muted">Method: </span>
                <strong>{paymentMethodLabel(order.paymentMethod)}</strong>
              </div>
              <div className="small mb-2">
                <span className="qb-text-muted">Status: </span>
                <strong>{paymentStatusLabel(order.paymentStatus)}</strong>
              </div>
              {order.paymentReference && (
                <div className="small mb-2">
                  <span className="qb-text-muted">Reference: </span>
                  <strong>{order.paymentReference}</strong>
                </div>
              )}
              {order.paymentReversalReference && (
                <div className="small mb-2">
                  <span className="qb-text-muted">Simulated reversal: </span>
                  <strong>{order.paymentReversalReference}</strong>
                  {order.paymentReversalAt && (
                    <span className="d-block qb-text-muted">{formatDate(order.paymentReversalAt)}</span>
                  )}
                  <span className="d-block qb-text-muted">No real refund was created.</span>
                </div>
              )}
              <div className="small">
                <span className="qb-text-muted">Restaurant: </span>
                <strong>{order.kitchenQueued ? 'Can start preparing' : 'Waiting for payment'}</strong>
              </div>
            </aside>

            <aside className="qb-card">
              <h2 className="h5 mb-3">Delivery Snapshot</h2>
              <div className="fw-semibold">{order.deliveryName}</div>
              <div className="small mb-2">{order.deliveryPhone}</div>
              <div className="small">
                {order.deliveryAddress}
                <br />
                PIN {order.deliveryPinCode}
              </div>
              {order.cookingInstructions && (
                <div className="small mt-3">
                  <span className="qb-text-muted">Cooking: </span>
                  {order.cookingInstructions}
                </div>
              )}
              {order.deliveryInstructions && (
                <div className="small mt-1">
                  <span className="qb-text-muted">Delivery: </span>
                  {order.deliveryInstructions}
                </div>
              )}
              {!order.kitchenQueued && order.status !== 'CANCELLED' && (
                <div className="alert alert-warning small mt-3 mb-0 d-flex gap-2">
                  <AlertTriangle size={16} className="flex-shrink-0 mt-1" aria-hidden="true" />
                  <span>
                    The restaurant will not start this order until the demo payment is completed.
                  </span>
                </div>
              )}
            </aside>
          </div>
        </div>
      </div>
    </main>
  )
}

export default OrderReceiptPage
