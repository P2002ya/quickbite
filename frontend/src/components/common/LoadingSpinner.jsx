
function LoadingSpinner({
  message = 'Please wait...',
  fullPage = false,
}) {
  return (
    <div
      className={`d-flex flex-column
        align-items-center
        justify-content-center
        gap-3 py-4
        ${fullPage ? 'qb-loading-page' : ''}`}
      role="status"
      aria-live="polite"
    >
      <div
        className="spinner-border qb-text-primary"
        aria-hidden="true"
      />

      <p className="qb-text-muted mb-0">
        {message}
      </p>
    </div>
  )
}

export default LoadingSpinner
