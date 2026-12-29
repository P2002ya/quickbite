import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { CheckCircle2, Receipt } from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import { getOrderReceipt } from '../../api/checkoutApi'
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

function OrderConfirmationPage() {
  const { orderId } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const [order, setOrder] = useState(location.state?.order || null)
  const [loading, setLoading] = useState(!location.state?.order)
  const [error, setError] = useState('')

  useEffect(() => {
    if (order) return undefined
    let cancelled = false
    ;(async () => {
      setLoading(true)
      try {
        const response = await getOrderReceipt(orderId)
        if (!cancelled) {
          if (response?.success && response.data) {
            setOrder(response.data)
          } else {
            setError(response?.message || 'Order not found')
          }
        }
      } catch (err) {
        if (!cancelled) {
          setError(err?.response?.data?.message || 'Unable to load order confirmation.')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [order, orderId])

  useEffect(() => {
    if (order?.paymentActionRequired) {
      navigate(`/orders/${order.id}`, {
        replace: true,
        state: {
          paymentRecovery: true,
          message: 'Complete or cancel the unpaid simulated UPI attempt.',
        },
      })
    }
  }, [order, navigate])

  if (loading) {
    return (
      <main className="qb-page qb-section">
        <div className="container py-5 text-center">
          <LoadingSpinner label="Loading confirmation…" />
        </div>
      </main>
    )
  }

  if (error || !order) {
    return (
      <main className="qb-page qb-section">
        <div className="container">
          <AlertMessage type="error" message={error || 'Order not found'} />
          <Link to="/orders" className="btn btn-outline-dark mt-3">
            View Orders
          </Link>
        </div>
      </main>
    )
  }

  return (
    <main className="qb-page qb-section">
      <div className="container" style={{ maxWidth: 720 }}>
        <div className="qb-card text-center py-4 px-3 mb-4">
          <CheckCircle2 size={48} className="text-success mb-3" aria-hidden="true" />
          <p className="qb-text-primary fw-bold mb-1">ORDER CONFIRMED</p>
          <h1 className="h3 fw-bold mb-2">Thanks! Your order is placed</h1>
          <p className="qb-text-muted mb-0">
            Order #{order.id} from {order.restaurantName} is {orderStatusLabel(order.status).toLowerCase()}.
          </p>
          {location.state?.message && (
            <p className="small text-success mt-3 mb-0">{location.state.message}</p>
          )}
        </div>

        <section className="qb-card mb-4">
          <h2 className="h5 mb-3 d-flex align-items-center gap-2">
            <Receipt size={18} aria-hidden="true" />
            Receipt Snapshot
          </h2>
          <div className="row g-3 small">
            <div className="col-6">
              <div className="qb-text-muted">Status</div>
              <div className="fw-semibold">{orderStatusLabel(order.status)}</div>
            </div>
            <div className="col-6">
              <div className="qb-text-muted">Placed</div>
              <div className="fw-semibold">{formatDate(order.createdAt)}</div>
            </div>
            <div className="col-6">
              <div className="qb-text-muted">Payment</div>
              <div className="fw-semibold">
                {paymentMethodLabel(order.paymentMethod)} · {paymentStatusLabel(order.paymentStatus)}
              </div>
            </div>
            <div className="col-6">
              <div className="qb-text-muted">Total</div>
              <div className="fw-bold qb-text-primary">{formatMoney(order.totalAmount)}</div>
            </div>
            <div className="col-12">
              <div className="qb-text-muted">Deliver to</div>
              <div className="fw-semibold">
                {order.deliveryName} · {order.deliveryPhone}
              </div>
              <div>
                {order.deliveryAddress} · PIN {order.deliveryPinCode}
              </div>
            </div>
          </div>

          {Array.isArray(order.items) && order.items.length > 0 && (
            <div className="mt-3 pt-3 border-top">
              {order.items.map((item) => (
                <div key={item.id} className="d-flex justify-content-between small mb-1">
                  <span>
                    {item.foodNameSnapshot} × {item.quantity}
                  </span>
                  <span>{formatMoney(item.lineTotal)}</span>
                </div>
              ))}
            </div>
          )}
        </section>

        <div className="d-flex flex-wrap gap-2 justify-content-center">
          <Link to={`/orders/${order.id}`} className="qb-btn qb-btn-primary text-decoration-none">
            View Full Receipt
          </Link>
          <Link to="/orders" className="qb-btn qb-btn-outline text-decoration-none">
            Order History
          </Link>
          <Link to="/restaurants" className="btn btn-link">
            Continue browsing
          </Link>
        </div>
      </div>
    </main>
  )
}

export default OrderConfirmationPage
