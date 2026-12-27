import { useEffect, useState } from 'react'
import { AlertTriangle, CheckCircle2, Home, MapPin, Navigation, X } from 'lucide-react'

import AlertMessage from '../common/AlertMessage'
import Button from '../common/Button'
import useAuth from '../../hooks/useAuth'
import useCart from '../../hooks/useCart'
import useDeliveryLocation from '../../hooks/useDeliveryLocation'

function LocationSelectorModal() {
  const { isAuthenticated, isCustomer } = useAuth()
  const { cartCount } = useCart()
  const {
    location,
    savedAddresses,
    addressesLoading,
    addressesError,
    hasIncompleteDefaultAddress,
    serviceableCount,
    checkingServiceability,
    serviceabilityError,
    selectorOpen,
    closeSelector,
    applyManualLocation,
    selectSavedAddress,
    clearLocation,
  } = useDeliveryLocation()

  const [pinInput, setPinInput] = useState('')
  const [cityInput, setCityInput] = useState('')
  const [formError, setFormError] = useState('')
  const [statusNotice, setStatusNotice] = useState('')
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    if (!selectorOpen) return
    setPinInput(location?.pinCode || '')
    setCityInput(location?.city || '')
    setFormError('')
    setStatusNotice('')
  }, [selectorOpen, location?.pinCode, location?.city])

  useEffect(() => {
    if (!selectorOpen) return undefined
    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        closeSelector()
      }
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [selectorOpen, closeSelector])

  if (!selectorOpen) {
    return null
  }

  async function handleManualApply(event) {
    event.preventDefault()
    if (submitting) return

    setFormError('')
    setStatusNotice('')
    setSubmitting(true)
    try {
      const result = await applyManualLocation({
        pinCode: pinInput,
        city: cityInput,
      })

      if (!result.ok) {
        setFormError(result.error)
        return
      }

      if (typeof result.count === 'number' && result.count > 0) {
        closeSelector()
      } else if (result.count === 0) {
        setStatusNotice(
          `No open restaurants currently deliver to PIN ${result.pinCode}. Discovery now shows the unsupported-area notice until you pick a different PIN.`
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  async function handleSelectSaved(address) {
    if (submitting) return
    setFormError('')
    setStatusNotice('')
    setSubmitting(true)
    try {
      const result = await selectSavedAddress(address)
      if (!result.ok) {
        setFormError(result.error)
        return
      }
      if (typeof result.count === 'number' && result.count > 0) {
        closeSelector()
      } else if (result.count === 0) {
        setStatusNotice(
          `No open restaurants currently deliver to saved PIN ${result.pinCode}.`
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  function handleClearLocation() {
    clearLocation()
    setPinInput('')
    setCityInput('')
    setFormError('')
    setStatusNotice('')
    closeSelector()
  }

  return (
    <div
      className="modal d-block"
      style={{ backgroundColor: 'rgba(17, 24, 39, 0.55)', zIndex: 1060 }}
      role="dialog"
      aria-modal="true"
      aria-labelledby="locationSelectorTitle"
      onClick={(e) => {
        if (e.target === e.currentTarget) closeSelector()
      }}
    >
      <div className="modal-dialog modal-dialog-centered modal-dialog-scrollable">
        <div className="modal-content rounded-4 border-0 shadow-lg overflow-hidden">
          <div className="modal-header border-bottom px-4 py-3">
            <div className="d-flex align-items-center gap-2">
              <MapPin size={20} className="qb-text-primary" aria-hidden="true" />
              <h2 className="modal-title h5 fw-bold mb-0" id="locationSelectorTitle">
                Select Delivery Location
              </h2>
            </div>
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary rounded-circle p-1 d-inline-flex align-items-center justify-content-center"
              aria-label="Close location selector"
              onClick={closeSelector}
            >
              <X size={18} />
            </button>
          </div>

          <div className="modal-body p-4">
            <p className="small qb-text-muted mb-3">
              Choose your 6-digit delivery PIN code to view restaurants and meals that serve your area.
            </p>

            {cartCount > 0 && (
              <div className="alert alert-info py-2 px-3 small mb-3" role="status">
                Changing your delivery location preserves your existing {cartCount} cart item(s).
              </div>
            )}

            <AlertMessage type="error" message={formError} onClose={() => setFormError('')} />
            <AlertMessage type="error" message={serviceabilityError} />

            {statusNotice && (
              <div className="alert alert-warning small d-flex align-items-start gap-2 mb-3" role="status">
                <AlertTriangle size={18} className="flex-shrink-0 mt-1" aria-hidden="true" />
                <span>{statusNotice}</span>
              </div>
            )}

            {location?.pinCode && !checkingServiceability && serviceableCount > 0 && !statusNotice && (
              <div className="alert alert-success py-2 px-3 small d-flex align-items-center gap-2 mb-3">
                <CheckCircle2 size={16} aria-hidden="true" />
                <span>
                  {serviceableCount} open restaurant(s) deliver to PIN <strong>{location.pinCode}</strong>
                  {location.city ? ` (${location.city})` : ''}.
                </span>
              </div>
            )}

            <form onSubmit={handleManualApply} noValidate className="mb-4">
              <div className="row g-2">
                <div className="col-12 col-sm-6">
                  <label htmlFor="qbGlobalPinInput" className="qb-label">
                    Delivery PIN Code <span className="text-danger">*</span>
                  </label>
                  <input
                    id="qbGlobalPinInput"
                    type="text"
                    inputMode="numeric"
                    maxLength={6}
                    className="qb-input"
                    placeholder="e.g. 411004"
                    value={pinInput}
                    onChange={(e) => {
                      setPinInput(e.target.value)
                      setFormError('')
                    }}
                    disabled={submitting}
                    autoFocus
                  />
                </div>

                <div className="col-12 col-sm-6">
                  <label htmlFor="qbGlobalCityInput" className="qb-label">
                    City / Area Label (Optional)
                  </label>
                  <input
                    id="qbGlobalCityInput"
                    type="text"
                    maxLength={60}
                    className="qb-input"
                    placeholder="e.g. Pune"
                    value={cityInput}
                    onChange={(e) => setCityInput(e.target.value)}
                    disabled={submitting}
                  />
                </div>
              </div>

              <div className="d-flex flex-wrap gap-2 mt-3">
                <Button type="submit" loading={submitting || checkingServiceability}>
                  <Navigation size={16} aria-hidden="true" />
                  <span>{submitting || checkingServiceability ? 'Checking...' : 'Apply Location'}</span>
                </Button>

                {location?.pinCode && (
                  <button
                    type="button"
                    className="btn btn-outline-secondary"
                    disabled={submitting}
                    onClick={handleClearLocation}
                  >
                    Browse All Areas
                  </button>
                )}

                <button
                  type="button"
                  className="btn btn-link text-decoration-none ms-auto"
                  onClick={closeSelector}
                >
                  Cancel
                </button>
              </div>
            </form>

            {isAuthenticated && isCustomer && (
              <section className="border-top pt-3" aria-label="Saved delivery addresses">
                <h3 className="h6 fw-bold mb-2 d-flex align-items-center gap-2">
                  <Home size={16} className="qb-text-primary" aria-hidden="true" />
                  <span>Your Saved Addresses</span>
                </h3>

                {addressesError && (
                  <AlertMessage type="error" message={addressesError} />
                )}

                {hasIncompleteDefaultAddress && (
                  <p className="small text-warning-emphasis bg-warning-subtle rounded-3 p-2 mb-2">
                    Your migrated default address is missing a 6-digit PIN code and cannot be selected until completed in Profile.
                  </p>
                )}

                {addressesLoading ? (
                  <p className="small qb-text-muted mb-0">Loading saved addresses...</p>
                ) : savedAddresses.length === 0 ? (
                  <p className="small qb-text-muted mb-0">
                    No saved addresses found yet. Enter a PIN code above to browse serviceable kitchens.
                  </p>
                ) : (
                  <div className="d-flex flex-column gap-2">
                    {savedAddresses.map((addr) => {
                      const selectable = addr.deliveryComplete && Boolean(addr.pinCode)
                      const isSelected = location?.addressId === addr.id && location?.source === 'SAVED_ADDRESS'

                      return (
                        <button
                          key={addr.id}
                          type="button"
                          disabled={!selectable || submitting}
                          onClick={() => handleSelectSaved(addr)}
                          className={`text-start p-3 rounded-3 border w-100 ${
                            isSelected
                              ? 'border-warning bg-warning-subtle'
                              : selectable
                                ? 'bg-light border-secondary-subtle'
                                : 'bg-light border-danger-subtle opacity-75'
                          }`}
                        >
                          <div className="d-flex justify-content-between align-items-center gap-2 mb-1">
                            <span className="fw-bold small text-dark">
                              {addr.label}
                              {addr.defaultAddress && (
                                <span className="badge text-bg-warning ms-2">Default</span>
                              )}
                            </span>
                            {selectable ? (
                              <span className="badge text-bg-success">PIN {addr.pinCode}</span>
                            ) : (
                              <span className="badge text-bg-danger">Missing PIN</span>
                            )}
                          </div>
                          <div className="small qb-text-muted text-truncate">
                            {addr.addressLine}
                            {addr.city ? `, ${addr.city}` : ''}
                          </div>
                          {!selectable && (
                            <div className="small text-danger mt-1">
                              Incomplete legacy address — add a 6-digit PIN before ordering.
                            </div>
                          )}
                        </button>
                      )
                    })}
                  </div>
                )}
              </section>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}

export default LocationSelectorModal
