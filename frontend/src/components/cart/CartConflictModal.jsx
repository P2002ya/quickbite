import Button from '../common/Button'
import useCart from '../../hooks/useCart'

function CartConflictModal() {
  const {
    conflict,
    mutating,
    confirmRestaurantSwitch,
    cancelRestaurantSwitch,
  } = useCart()

  if (!conflict) return null

  const { item, details } = conflict

  return (
    <div
      className="modal fade show d-block"
      tabIndex="-1"
      role="dialog"
      aria-modal="true"
      aria-labelledby="cartSwitchModalTitle"
      style={{ backgroundColor: 'rgba(17, 24, 39, 0.55)' }}
    >
      <div className="modal-dialog modal-dialog-centered">
        <div className="modal-content border-0 shadow-lg rounded-4">
          <div className="modal-header border-bottom">
            <h2 id="cartSwitchModalTitle" className="h5 modal-title mb-0">
              Replace Existing Cart?
            </h2>
            <button
              type="button"
              className="btn-close"
              aria-label="Close"
              disabled={mutating}
              onClick={cancelRestaurantSwitch}
            />
          </div>

          <div className="modal-body">
            <p className="mb-2">
              Your cart currently contains items from{' '}
              <strong>{details.currentRestaurantName}</strong>.
            </p>
            {details.deliveryPinCode && (
              <p className="small text-success fw-semibold mb-2">
                Verified serviceable for PIN {details.deliveryPinCode}.
              </p>
            )}
            <p className="qb-text-muted mb-0">
              QuickBite allows food items from only one restaurant per order. Would you
              like to clear your current cart and add{' '}
              <strong>{item?.name}</strong> from{' '}
              <strong>{details.requestedRestaurantName}</strong> instead?
            </p>
          </div>

          <div className="modal-footer border-top">
            <Button
              type="button"
              variant="outline"
              disabled={mutating}
              onClick={cancelRestaurantSwitch}
            >
              Keep Current Cart
            </Button>

            <Button
              type="button"
              variant="primary"
              loading={mutating}
              onClick={confirmRestaurantSwitch}
            >
              {mutating ? 'Replacing...' : 'Replace Cart & Add Item'}
            </Button>
          </div>
        </div>
      </div>
    </div>
  )
}

export default CartConflictModal
