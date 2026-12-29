export function orderStatusLabel(status) {
  switch (status) {
    case 'PLACED':
      return 'Order placed'
    case 'CONFIRMED':
      return 'Accepted by restaurant'
    case 'PREPARING':
      return 'Being prepared'
    case 'READY':
      return 'Ready for delivery'
    case 'OUT_FOR_DELIVERY':
      return 'Out for delivery'
    case 'DELIVERED':
      return 'Delivered'
    case 'CANCELLED':
      return 'Cancelled'
    case 'REJECTED':
      return 'Declined by restaurant'
    default:
      return status ? String(status).replaceAll('_', ' ') : 'Unknown'
  }
}

export function paymentMethodLabel(method) {
  if (method === 'COD') return 'Cash on Delivery'
  if (method === 'SIMULATED_UPI') return 'Online Payment — Demo'
  return method || 'Payment'
}

export function paymentStatusLabel(status) {
  switch (status) {
    case 'PENDING':
      return 'Pay on delivery'
    case 'SIMULATED_PAID':
      return 'Demo payment completed'
    case 'SIMULATED_FAILED':
      return 'Demo payment declined'
    default:
      return status ? String(status).replaceAll('_', ' ') : 'Unknown'
  }
}
