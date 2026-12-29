import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ClipboardList, RefreshCw } from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import { getMyOrders } from '../../api/checkoutApi'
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

function OrderHistoryPage() {
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  async function loadOrders() {
    setLoading(true)
    setError('')
    try {
      const response = await getMyOrders()
      if (response?.success) {
        setOrders(Array.isArray(response.data) ? response.data : [])
      } else {
        setError(response?.message || 'Unable to load orders.')
      }
    } catch (err) {
      setError(err?.response?.data?.message || 'Unable to load orders.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadOrders()
  }, [])

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">YOUR ORDERS</p>
            <h1 className="display-6 fw-bold mb-1">Order History</h1>
            <p className="qb-text-muted mb-0">
              Receipts, payment recovery, and kitchen eligibility snapshots.
            </p>
          </div>
          <Button type="button" variant="outline" onClick={loadOrders} disabled={loading}>
            <RefreshCw size={15} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
        </div>

        {error && (
          <div className="mb-3">
            <AlertMessage type="error" message={error} />
          </div>
        )}

        {loading ? (
          <div className="py-5 text-center">
            <LoadingSpinner label="Loading orders…" />
          </div>
        ) : orders.length === 0 ? (
          <div className="qb-card text-center py-5 px-3">
            <ClipboardList size={40} className="qb-text-muted mb-3" aria-hidden="true" />
            <h2 className="h4 fw-bold mb-2">No orders yet</h2>
            <p className="qb-text-muted mb-4">
              When you place a checkout order, it will appear here with a full receipt.
            </p>
            <Link to="/restaurants" className="qb-btn qb-btn-primary text-decoration-none">
              Find Food
            </Link>
          </div>
        ) : (
          <div className="d-grid gap-3">
            {orders.map((order) => (
              <article key={order.id} className="qb-card">
                <div className="d-flex flex-wrap justify-content-between gap-3">
                  <div>
                    <div className="fw-bold fs-5 mb-1">
                      #{order.id} · {order.restaurantName}
                    </div>
                    <div className="small qb-text-muted mb-2">{formatDate(order.createdAt)}</div>
                    <div className="d-flex flex-wrap gap-2">
                      <span className="badge text-bg-light border">{orderStatusLabel(order.status)}</span>
                      <span className="badge text-bg-light border">
                        {paymentMethodLabel(order.paymentMethod)} · {paymentStatusLabel(order.paymentStatus)}
                      </span>
                      {order.paymentActionRequired && (
                        <span className="badge text-bg-warning">Finish or cancel payment</span>
                      )}
                    </div>
                  </div>
                  <div className="text-lg-end">
                    <div className="fw-bold qb-text-primary fs-5 mb-2">
                      {formatMoney(order.totalAmount)}
                    </div>
                    <Link
                      to={`/orders/${order.id}`}
                      className="btn btn-sm btn-outline-dark"
                    >
                      View Receipt
                    </Link>
                  </div>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    </main>
  )
}

export default OrderHistoryPage
