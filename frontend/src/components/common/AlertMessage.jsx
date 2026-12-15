
const alertVariants = {
  success: 'alert-success',
  error: 'alert-danger',
  warning: 'alert-warning',
  info: 'alert-info',
}

function AlertMessage({
  message,
  type = 'info',
  onClose,
}) {
  if (!message) {
    return null
  }

  const variant =
    alertVariants[type] || alertVariants.info

  return (
    <div
      className={`alert ${variant} d-flex
        align-items-start
        justify-content-between
        gap-3 mb-3`}
      role={type === 'error' ? 'alert' : 'status'}
    >
      <span>{message}</span>

      {onClose && (
        <button
          type="button"
          className="btn-close"
          aria-label="Close message"
          onClick={onClose}
        />
      )}
    </div>
  )
}

export default AlertMessage
