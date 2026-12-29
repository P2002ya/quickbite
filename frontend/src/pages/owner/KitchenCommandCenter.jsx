import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  AlertCircle,
  CheckCircle2,
  ChefHat,
  Clock3,
  CreditCard,
  Inbox,
  PackageCheck,
  RefreshCw,
  Search,
  ShoppingBag,
  Truck,
  X,
} from 'lucide-react'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'
import {
  acceptOwnerOrder,
  getOwnerOrder,
  getOwnerOrders,
  getRestaurantOperations,
  markOwnerOrderReady,
  markOwnerOutForDelivery,
  confirmOwnerDelivery,
  rejectOwnerOrder,
  startOwnerPreparation,
  updateKitchenBusyMode,
  updateKitchenCapacity,
} from '../../api/ownerOrderApi'

const statusMeta = {
  PLACED: { label: 'Incoming', icon: Inbox, className: 'text-bg-warning' },
  CONFIRMED: { label: 'Accepted', icon: CheckCircle2, className: 'text-bg-success' },
  PREPARING: { label: 'Preparing', icon: ChefHat, className: 'text-bg-primary' },
  READY: { label: 'Ready', icon: PackageCheck, className: 'text-bg-info' },
  OUT_FOR_DELIVERY: { label: 'Out for delivery', icon: Truck, className: 'text-bg-dark' },
  DELIVERED: { label: 'Completed', icon: CheckCircle2, className: 'text-bg-success' },
  CANCELLED: { label: 'Cancelled', icon: X, className: 'text-bg-secondary' },
  REJECTED: { label: 'Rejected', icon: X, className: 'text-bg-danger' },
}

function formatMoney(value) {
  return `₹${Number(value || 0).toFixed(2)}`
}

function formatDate(value) {
  if (!value) return '—'
  return new Date(value).toLocaleString()
}

function elapsed(value) {
  if (!value) return '—'
  const minutes = Math.max(0, Math.floor((Date.now() - new Date(value).getTime()) / 60000))
  if (minutes < 1) return 'Just now'
  if (minutes < 60) return `${minutes}m ago`
  const hours = Math.floor(minutes / 60)
  return `${hours}h ${minutes % 60}m ago`
}

function paymentLabel(method, status) {
  if (method === 'COD') return 'COD · Pay on delivery'
  if (method === 'SIMULATED_UPI') {
    return status === 'SIMULATED_PAID'
      ? 'Demo payment completed'
      : status === 'SIMULATED_FAILED'
        ? 'Demo payment declined'
        : 'Demo payment pending'
  }
  return `${method || 'Payment'} · ${status || 'Unknown'}`
}

function friendlyReason(reason) {
  if (!reason) return 'Operational action unavailable.'
  if (reason.includes('Payment is not eligible')) return 'Payment is not eligible for kitchen processing.'
  if (reason.includes('capacity')) return 'Accept/reject controls are unavailable until the kitchen capacity policy is enabled.'
  if (reason.includes('rejection')) return 'Rejection controls are unavailable until the rejection policy is enabled.'
  if (reason.includes('delivery')) return 'Delivery controls are unavailable until the delivery policy is enabled.'
  if (reason.includes('operational')) return 'Kitchen status controls are unavailable until the operational policy is enabled.'
  return reason
}

function statusLabel(status) {
  return statusMeta[status]?.label || status?.replaceAll('_', ' ') || 'Unknown'
}

function KitchenOrderCard({ order, selected, onSelect, onAction, acting }) {
  const meta = statusMeta[order.status] || statusMeta.PLACED
  const StatusIcon = meta.icon
  const action = order.permittedActions?.find((item) => item.action === 'ACCEPT')
    || order.permittedActions?.find((item) => item.action === 'REJECT')
    || order.permittedActions?.[0]
  const rejectAction = order.permittedActions?.find((item) => item.action === 'REJECT')

  return (
    <article className={`qb-card h-100 ${selected ? 'border border-warning' : ''}`}>
      <div className="d-flex justify-content-between align-items-start gap-2 mb-3">
        <div>
          <div className="fw-bold fs-5">#{order.id}</div>
          <div className="small qb-text-muted">{formatDate(order.createdAt)}</div>
        </div>

        <span className={`badge rounded-pill ${meta.className}`}>
          <StatusIcon size={13} className="me-1" aria-hidden="true" />
          {meta.label}
        </span>
      </div>

      <div className="d-flex align-items-center gap-2 mb-2">
        <Clock3 size={15} className="qb-text-muted" aria-hidden="true" />
        <span className="small">{elapsed(order.createdAt)}</span>
        {order.waitingForAcceptanceMinutes != null && order.status === 'PLACED' && (
          <span className="small qb-text-muted">· Waiting {order.waitingForAcceptanceMinutes}m</span>
        )}
        {order.status === 'READY' && order.permittedActions?.find(a => a.action === 'MARK_OUT_FOR_DELIVERY')?.enabled && (
          <Button type="button" fullWidth disabled={acting} onClick={() => onAction(order.id, 'MARK_OUT_FOR_DELIVERY')}>
            Mark out for delivery
          </Button>
        )}
        {order.status === 'OUT_FOR_DELIVERY' && order.permittedActions?.find(a => a.action === 'MARK_DELIVERED')?.enabled && (
          <Button type="button" fullWidth disabled={acting} onClick={() => onAction(order.id, 'MARK_DELIVERED')}>
            Confirm delivered
          </Button>
        )}
        {order.preparationElapsedMinutes != null && (
          <span className="small qb-text-muted">· Preparing {order.preparationElapsedMinutes}m</span>
        )}
        {order.preparationDurationMinutes != null && order.status === 'READY' && (
          <span className="small qb-text-muted">· Preparation {order.preparationDurationMinutes}m</span>
        )}
      </div>

      {order.needsAttention && (
        <div className="alert alert-warning small py-2 mb-3 d-flex gap-2">
          <AlertCircle size={15} className="flex-shrink-0 mt-1" aria-hidden="true" />
          <span>{order.attentionReason || 'This order needs attention.'}</span>
        </div>
      )}

      <div className="mb-3">
        <div className="fw-semibold">{order.dishSummary || 'Items on this order'}</div>
        <div className="small qb-text-muted">
          {order.itemCount || 0} item{order.itemCount === 1 ? '' : 's'} · {formatMoney(order.totalAmount)}
        </div>
      </div>

      {order.cookingInstructions && (
        <div className="alert alert-light border small py-2 mb-3">
          <strong>Cooking:</strong> {order.cookingInstructions}
        </div>
      )}

      {order.status === 'PLACED' && (
        <div className="d-flex flex-wrap gap-2 mb-3">
          {order.permittedActions?.find(a => a.action === 'ACCEPT')?.enabled && (
            <Button type="button" disabled={acting} onClick={() => onAction(order.id, 'ACCEPT')}>
              Accept
            </Button>
          )}
          {order.permittedActions?.find(a => a.action === 'REJECT')?.enabled && (
            <Button type="button" variant="outline" disabled={acting} onClick={() => onAction(order.id, 'REJECT')}>
              Reject
            </Button>
          )}
        </div>
      )}
      {order.status === 'CONFIRMED' && order.permittedActions?.find(a => a.action === 'MARK_PREPARING')?.enabled && (
        <Button type="button" fullWidth disabled={acting} onClick={() => onAction(order.id, 'MARK_PREPARING')}>
          Start preparation
        </Button>
      )}
      {order.status === 'PREPARING' && order.permittedActions?.find(a => a.action === 'MARK_READY')?.enabled && (
        <Button type="button" fullWidth disabled={acting} onClick={() => onAction(order.id, 'MARK_READY')}>
          Mark ready
        </Button>
      )}

      <div className="small mb-3">
        <CreditCard size={14} className="me-1" aria-hidden="true" />
        {paymentLabel(order.paymentMethod, order.paymentStatus)}
      </div>

      {action && !action.enabled && (
        <div className="small text-warning-emphasis mb-3 d-flex gap-2">
          <AlertCircle size={15} className="flex-shrink-0 mt-1" aria-hidden="true" />
          <span>{friendlyReason(action.reason)}</span>
        </div>
      )}

      {rejectAction && !rejectAction.enabled && rejectAction.reason && (
        <div className="small text-warning-emphasis mb-3 d-flex gap-2">
          <AlertCircle size={15} className="flex-shrink-0 mt-1" aria-hidden="true" />
          <span>{friendlyReason(rejectAction.reason)}</span>
        </div>
      )}

      <Button type="button" variant="outline" fullWidth onClick={() => onSelect(order.id)}>
        View order details
      </Button>
    </article>
  )
}

function DetailModal({ order, loading, error, onClose, onRetry }) {
  if (!order && !loading && !error) return null
  const items = Array.isArray(order?.items) ? order.items : []
  const history = Array.isArray(order?.statusHistory) ? order.statusHistory : []

  return (
    <div className="modal d-block" role="dialog" aria-modal="true" aria-labelledby="kitchenOrderDetailTitle" style={{ background: 'rgba(15,23,42,.55)' }}>
      <div className="modal-dialog modal-dialog-centered modal-dialog-scrollable modal-lg">
        <div className="modal-content">
          <div className="modal-header">
            <h2 id="kitchenOrderDetailTitle" className="modal-title h5 mb-0">
              {order ? `Order #${order.id} details` : 'Order details'}
            </h2>
            <button type="button" className="btn-close" aria-label="Close order details" onClick={onClose} />
          </div>
          <div className="modal-body">
            {loading && <LoadingSpinner message="Loading order details..." />}
            {error && <AlertMessage type="error" message={error} onClose={onRetry} />}
            {order && (
              <>
                <div className="d-flex flex-wrap justify-content-between gap-2 mb-3">
                  <span className="badge text-bg-light border">{statusLabel(order.status)}</span>
                  <span className="small qb-text-muted">Placed {formatDate(order.createdAt)}</span>
                </div>
                <div className="row g-3">
                  <div className="col-12 col-lg-7">
                    <h3 className="h6">Items</h3>
                    {items.map((item) => (
                      <div key={item.id} className="d-flex justify-content-between gap-3 border-bottom py-2">
                        <div>
                          <div className="fw-semibold">{item.foodNameSnapshot}</div>
                          <div className="small qb-text-muted">{formatMoney(item.unitPriceSnapshot)} × {item.quantity}</div>
                        </div>
                        <span className="fw-semibold">{formatMoney(item.lineTotal)}</span>
                      </div>
                    ))}
                    {order.cookingInstructions && <div className="alert alert-light border small mt-3 mb-0"><strong>Cooking:</strong> {order.cookingInstructions}</div>}
                    {order.deliveryInstructions && <div className="small mt-2"><strong>Delivery:</strong> {order.deliveryInstructions}</div>}
                  </div>
                  <div className="col-12 col-lg-5">
                    <h3 className="h6">Payment & totals</h3>
                    <div className="small mb-2">{paymentLabel(order.paymentMethod, order.paymentStatus)}</div>
                    <div className="d-flex justify-content-between small mb-1"><span>Subtotal</span><span>{formatMoney(order.subtotalAmount)}</span></div>
                    <div className="d-flex justify-content-between small mb-1"><span>Delivery</span><span>{formatMoney(order.deliveryFeeSnapshot)}</span></div>
                    <div className="d-flex justify-content-between small mb-2"><span>Discount</span><span>−{formatMoney(order.discountAmount)}</span></div>
                    <div className="d-flex justify-content-between fw-bold border-top pt-2"><span>Total</span><span>{formatMoney(order.totalAmount)}</span></div>
                    <h3 className="h6 mt-4">Delivery snapshot</h3>
                    <div className="small">{order.deliveryName}</div>
                    <div className="small">{order.deliveryPhone}</div>
                    <div className="small">{order.deliveryAddress}</div>
                    <div className="small">PIN {order.deliveryPinCode}</div>
                  </div>
                </div>
                <h3 className="h6 mt-4">Status history</h3>
                {history.length === 0 ? <p className="small qb-text-muted mb-0">No status history recorded.</p> : (
                  <ol className="small mb-0">
                    {history.map((entry, index) => (
                      <li key={`${entry.createdAt}-${index}`} className="mb-2">
                        <strong>{entry.fromStatus ? `${statusLabel(entry.fromStatus)} → ${statusLabel(entry.toStatus)}` : statusLabel(entry.toStatus)}</strong>
                        <div className="qb-text-muted">{formatDate(entry.createdAt)}</div>
                        {entry.note && <div>{entry.note}</div>}
                      </li>
                    ))}
                  </ol>
                )}
              </>
            )}
          </div>
          <div className="modal-footer">
            <Button type="button" variant="outline" onClick={onClose}>Close</Button>
          </div>
        </div>
      </div>
    </div>
  )
}

function KitchenCommandCenter({ restaurant }) {
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [paymentFilter, setPaymentFilter] = useState('ALL')
  const [sortNewest, setSortNewest] = useState(true)
  const [selectedId, setSelectedId] = useState(null)
  const [detail, setDetail] = useState(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState('')
  const [operations, setOperations] = useState(null)
  const [capacityDraft, setCapacityDraft] = useState('10')
  const [actingId, setActingId] = useState(null)
  const [actionError, setActionError] = useState('')
  const [actionSuccess, setActionSuccess] = useState('')
  const [rejectId, setRejectId] = useState(null)
  const [rejectReason, setRejectReason] = useState('')

  const loadOrders = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const response = await getOwnerOrders()
      if (response?.success && Array.isArray(response.data)) setOrders(response.data)
      else setError(response?.message || 'Unable to load kitchen orders.')
    } catch (err) {
      setError(err?.response?.data?.message || 'Unable to load kitchen orders.')
    } finally {
      setLoading(false)
    }
  }, [])

  const loadOperations = useCallback(async () => {
    try {
      const response = await getRestaurantOperations()
      if (response?.success && response.data) {
        setOperations(response.data)
        setCapacityDraft(String(response.data.maximumCapacity))
      }
    } catch (err) {
      setOperations(null)
      setActionError(err?.response?.data?.message || 'Unable to load kitchen operations.')
    }
  }, [])

  useEffect(() => { loadOrders(); loadOperations() }, [loadOrders, loadOperations])

  const loadDetail = useCallback(async (id) => {
    setDetailLoading(true)
    setDetailError('')
    try {
      const response = await getOwnerOrder(id)
      if (response?.success && response.data) setDetail(response.data)
      else setDetailError(response?.message || 'Unable to load order details.')
    } catch (err) {
      setDetailError(err?.response?.data?.message || 'Unable to load order details.')
    } finally {
      setDetailLoading(false)
    }
  }, [])

  useEffect(() => {
    if (selectedId) {
      setDetail(null)
      loadDetail(selectedId)
    }
  }, [selectedId, loadDetail])

  const counts = useMemo(() => ({
    incoming: orders.filter(o => o.status === 'PLACED' && o.activeKitchenQueueEligible).length,
    accepted: orders.filter(o => o.status === 'CONFIRMED' && o.activeKitchenQueueEligible).length,
    preparing: orders.filter(o => o.status === 'PREPARING' && o.activeKitchenQueueEligible).length,
    ready: orders.filter(o => o.status === 'READY' && o.activeKitchenQueueEligible).length,
    delivery: orders.filter(o => o.status === 'OUT_FOR_DELIVERY' && o.activeKitchenQueueEligible).length,
    completed: orders.filter(o => o.status === 'DELIVERED').length,
    cancelledRejected: orders.filter(o => o.status === 'CANCELLED' || o.status === 'REJECTED').length,
  }), [orders])

  const filtered = useMemo(() => {
    const term = search.trim().toLowerCase()
    return orders
      .filter(o => !term || String(o.id).includes(term))
      .filter(o => statusFilter === 'ALL' || o.status === statusFilter)
      .filter(o => paymentFilter === 'ALL' || o.paymentStatus === paymentFilter)
      .sort((a, b) => sortNewest
        ? new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
        : new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime())
  }, [orders, search, statusFilter, paymentFilter, sortNewest])

  const activeOrders = filtered.filter(o => o.activeKitchenQueueEligible && ['PLACED', 'CONFIRMED', 'PREPARING', 'READY'].includes(o.status))
  const deliveryOrders = filtered.filter(o => o.status === 'OUT_FOR_DELIVERY')
  const historyOrders = filtered.filter(o => ['DELIVERED', 'CANCELLED', 'REJECTED'].includes(o.status))

  function clearFilters() {
    setSearch('')
    setStatusFilter('ALL')
    setPaymentFilter('ALL')
    setSortNewest(true)
  }

  async function handleAction(id, action) {
    if (actingId) return
    if (action === 'REJECT') {
      setRejectId(id)
      setRejectReason('')
      return
    }
    setActingId(id)
    setActionError('')
    setActionSuccess('')
    try {
      let response
      if (action === 'ACCEPT') response = await acceptOwnerOrder(id)
      if (action === 'MARK_PREPARING') response = await startOwnerPreparation(id)
      if (action === 'MARK_READY') response = await markOwnerOrderReady(id)
      if (action === 'MARK_OUT_FOR_DELIVERY') response = await markOwnerOutForDelivery(id)
      if (action === 'MARK_DELIVERED') response = await confirmOwnerDelivery(id)
      if (response?.success) {
        setActionSuccess(response.message || 'Order updated.')
        await loadOrders()
        await loadOperations()
        if (selectedId === id) await loadDetail(id)
      }
    } catch (err) {
      setActionError(err?.response?.data?.message || 'Unable to update order.')
    } finally {
      setActingId(null)
    }
  }

  async function submitReject() {
    if (!rejectId || !rejectReason.trim() || actingId) return
    setActingId(rejectId)
    setActionError('')
    try {
      const response = await rejectOwnerOrder(rejectId, rejectReason.trim())
      if (response?.success) {
        setActionSuccess(response.message || 'Order rejected.')
        setRejectId(null)
        setRejectReason('')
        await loadOrders()
        await loadOperations()
      }
    } catch (err) {
      setActionError(err?.response?.data?.message || 'Unable to reject order.')
    } finally {
      setActingId(null)
    }
  }

  async function saveCapacity() {
    const value = Number(capacityDraft)
    if (!Number.isInteger(value) || value < 1 || value > 100) {
      setActionError('Capacity must be a whole number from 1 to 100.')
      return
    }
    setActingId('operations')
    setActionError('')
    try {
      const response = await updateKitchenCapacity(value)
      if (response?.success) {
        setOperations(response.data)
        setCapacityDraft(String(response.data.maximumCapacity))
        setActionSuccess(response.message || 'Capacity updated.')
        await loadOrders()
      }
    } catch (err) {
      setActionError(err?.response?.data?.message || 'Unable to update capacity.')
    } finally {
      setActingId(null)
    }
  }

  async function toggleBusy() {
    if (!operations || actingId) return
    setActingId('operations')
    setActionError('')
    try {
      const response = await updateKitchenBusyMode(!operations.busyMode)
      if (response?.success) {
        setOperations(response.data)
        setActionSuccess(response.message || 'Busy mode updated.')
        await loadOrders()
      }
    } catch (err) {
      setActionError(err?.response?.data?.message || 'Unable to update busy mode.')
    } finally {
      setActingId(null)
    }
  }

  return (
    <section>
      <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-4">
        <div>
          <p className="qb-text-primary fw-bold mb-1">SMART KITCHEN COMMAND CENTER</p>
          <h2 className="h3 mb-1">{restaurant?.name || 'Kitchen operations'}</h2>
          <p className="qb-text-muted mb-0">Actual orders, queue workload and historical order inspection.</p>
        </div>
        <Button type="button" variant="outline" onClick={loadOrders} disabled={loading}>
          <RefreshCw size={15} className="me-1" aria-hidden="true" /> Refresh
        </Button>
      </div>

      {actionSuccess && <AlertMessage type="success" message={actionSuccess} onClose={() => setActionSuccess('')} />}
      {actionError && <AlertMessage type="error" message={actionError} onClose={() => setActionError('')} />}

      {operations && (
        <div className="qb-card mb-4">
          <div className="d-flex flex-wrap justify-content-between gap-3">
            <div>
              <h3 className="h5 mb-2">Kitchen capacity</h3>
              <div className="fw-bold fs-4">{operations.activeOrderCount} / {operations.maximumCapacity}</div>
              <div className="small qb-text-muted">
                {operations.remainingCapacity} remaining · {operations.utilizationPercent}% utilized
              </div>
              {operations.workloadExceedsCapacity && <div className="small text-warning-emphasis mt-2">Existing workload exceeds the newly configured capacity. Existing accepted orders may continue.</div>}
            </div>
            <div className="d-flex flex-wrap align-items-end gap-2">
              <div>
                <label htmlFor="capacityDraft" className="qb-label">Maximum active orders</label>
                <input id="capacityDraft" type="number" min="1" max="100" className="qb-input" value={capacityDraft} onChange={e => setCapacityDraft(e.target.value)} />
              </div>
              <Button type="button" variant="outline" disabled={actingId === 'operations'} onClick={saveCapacity}>Save capacity</Button>
              <Button type="button" variant={operations.busyMode ? 'primary' : 'outline'} disabled={actingId === 'operations'} onClick={toggleBusy}>
                {operations.busyMode ? 'Turn busy mode off' : 'Turn busy mode on'}
              </Button>
            </div>
          </div>
        </div>
      )}

      <div className="row g-3 mb-4">
        {[
          ['Incoming', counts.incoming, Inbox],
          ['Accepted', counts.accepted, CheckCircle2],
          ['Preparing', counts.preparing, ChefHat],
          ['Ready', counts.ready, PackageCheck],
          ['Out for delivery', counts.delivery, Truck],
          ['Completed', counts.completed, CheckCircle2],
          ['Cancelled / rejected', counts.cancelledRejected, X],
        ].map(([label, count, Icon]) => (
          <div key={label} className="col-6 col-md-4 col-xl">
            <div className="qb-card h-100 py-3">
              <Icon size={18} className="qb-text-primary mb-2" aria-hidden="true" />
              <div className="fw-bold fs-4">{count}</div>
              <div className="small qb-text-muted">{label}</div>
            </div>
          </div>
        ))}
      </div>

      <div className="qb-card mb-4">
        <div className="row g-2 align-items-end">
          <div className="col-12 col-lg-4">
            <label htmlFor="kitchenSearch" className="qb-label">Search order ID</label>
            <div className="input-group">
              <span className="input-group-text"><Search size={15} aria-hidden="true" /></span>
              <input id="kitchenSearch" className="qb-input" value={search} onChange={e => setSearch(e.target.value)} placeholder="e.g. 42" />
            </div>
          </div>
          <div className="col-6 col-lg-2">
            <label htmlFor="kitchenStatus" className="qb-label">Status</label>
            <select id="kitchenStatus" className="qb-input" value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
              <option value="ALL">All statuses</option>
              {Object.keys(statusMeta).map(status => <option key={status} value={status}>{statusLabel(status)}</option>)}
            </select>
          </div>
          <div className="col-6 col-lg-2">
            <label htmlFor="kitchenPayment" className="qb-label">Payment</label>
            <select id="kitchenPayment" className="qb-input" value={paymentFilter} onChange={e => setPaymentFilter(e.target.value)}>
              <option value="ALL">All payments</option>
              <option value="PENDING">COD pending</option>
              <option value="SIMULATED_PAID">Demo paid</option>
              <option value="SIMULATED_FAILED">Demo failed</option>
            </select>
          </div>
          <div className="col-6 col-lg-2">
            <label htmlFor="kitchenSort" className="qb-label">Sort</label>
            <select id="kitchenSort" className="qb-input" value={sortNewest ? 'NEWEST' : 'OLDEST'} onChange={e => setSortNewest(e.target.value === 'NEWEST')}>
              <option value="NEWEST">Newest first</option>
              <option value="OLDEST">Oldest first</option>
            </select>
          </div>
          <div className="col-6 col-lg-2">
            <Button type="button" variant="outline" fullWidth onClick={clearFilters}>Clear filters</Button>
          </div>
        </div>
      </div>

      {error && <AlertMessage type="error" message={error} onClose={() => setError('')} />}
      {loading ? <LoadingSpinner message="Loading kitchen orders..." /> : (
        <>
          <QueueSection title="Incoming & kitchen preparation" orders={activeOrders} onSelect={setSelectedId} onAction={handleAction} actingId={actingId} empty="No active kitchen orders match the current filters." />
          <QueueSection title="Out for delivery" orders={deliveryOrders} onSelect={setSelectedId} onAction={handleAction} actingId={actingId} empty="No out-for-delivery orders match the current filters." />
          <QueueSection title="Completed and cancelled / rejected history" orders={historyOrders} onSelect={setSelectedId} onAction={handleAction} actingId={actingId} empty="No historical orders match the current filters." />
        </>
      )}

      <DetailModal
        order={detail}
        loading={detailLoading}
        error={detailError}
        onClose={() => { setSelectedId(null); setDetail(null); setDetailError('') }}
        onRetry={() => selectedId && loadDetail(selectedId)}
      />

      {rejectId && (
        <div className="modal d-block" role="dialog" aria-modal="true" aria-labelledby="rejectOrderTitle" style={{ background: 'rgba(15,23,42,.55)' }}>
          <div className="modal-dialog modal-dialog-centered">
            <div className="modal-content">
              <div className="modal-header"><h2 id="rejectOrderTitle" className="modal-title h5">Reject order #{rejectId}</h2></div>
              <div className="modal-body">
                <label htmlFor="rejectReason" className="qb-label">Rejection reason *</label>
                <textarea id="rejectReason" className="qb-input" rows="4" maxLength="500" value={rejectReason} onChange={e => setRejectReason(e.target.value)} />
              </div>
              <div className="modal-footer">
                <Button type="button" variant="outline" disabled={actingId === rejectId} onClick={() => { setRejectId(null); setRejectReason('') }}>Cancel</Button>
                <Button type="button" disabled={!rejectReason.trim() || actingId === rejectId} onClick={submitReject}>Reject order</Button>
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  )
}

function QueueSection({ title, orders, onSelect, onAction, actingId, empty }) {
  return (
    <section className="mb-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h3 className="h5 mb-0">{title}</h3>
        <span className="badge text-bg-light border">{orders.length}</span>
      </div>
      {orders.length === 0 ? (
        <div className="qb-card text-center py-4">
          <ShoppingBag size={28} className="qb-text-muted mb-2" aria-hidden="true" />
          <p className="qb-text-muted mb-0">{empty}</p>
        </div>
      ) : (
        <div className="row g-3">
          {orders.map(order => (
            <div key={order.id} className="col-12 col-md-6 col-xl-4">
              <KitchenOrderCard order={order} selected={false} onSelect={onSelect} onAction={onAction} acting={actingId === order.id} />
            </div>
          ))}
        </div>
      )}
    </section>
  )
}

export default KitchenCommandCenter
