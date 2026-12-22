import { CheckCircle2, AlertCircle, X } from 'lucide-react'
import useCart from '../../hooks/useCart'

function ToastBanner() {
  const { notice, error, clearFeedback } = useCart()

  if (!notice && !error) {
    return null
  }

  const isError = Boolean(error)

  return (
    <div className="qb-toast-wrap" role={isError ? 'alert' : 'status'} aria-live="polite">
      <div className={`qb-toast ${isError ? 'qb-toast--error' : 'qb-toast--success'}`}>
        <span className="flex-shrink-0" aria-hidden="true">
          {isError ? <AlertCircle size={18} /> : <CheckCircle2 size={18} />}
        </span>
        <span className="small fw-semibold flex-grow-1">{isError ? error : notice}</span>
        <button
          type="button"
          className="btn btn-sm p-0 border-0 text-reset opacity-75"
          aria-label="Dismiss notification"
          onClick={clearFeedback}
        >
          <X size={16} />
        </button>
      </div>
    </div>
  )
}

export default ToastBanner
