import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

export function createCheckoutRequestId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `qb${crypto.randomUUID().replace(/-/g, '').slice(0, 30)}`
  }
  return `qb${Date.now()}${Math.random().toString(36).slice(2, 10)}`
}

export async function getAvailableCoupons() {
  const response = await axiosClient.get('/checkout/coupons')
  return response.data
}

export async function previewCheckout({
  deliveryAddressId = null,
  deliveryPinCode = null,
  couponCode = null,
} = {}) {
  const headers = await getCsrfHeaders()
  const payload = {}
  if (deliveryAddressId !== null && deliveryAddressId !== undefined) {
    payload.deliveryAddressId = deliveryAddressId
  }
  if (deliveryPinCode) {
    payload.deliveryPinCode = deliveryPinCode
  }
  if (couponCode) {
    payload.couponCode = couponCode
  }
  const response = await axiosClient.post('/checkout/preview', payload, { headers })
  return response.data
}

export async function placeOrder(payload) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post('/checkout', payload, { headers })
  return response.data
}

export async function getMyOrders() {
  const response = await axiosClient.get('/orders')
  return response.data
}

export async function getOrderReceipt(orderId) {
  const response = await axiosClient.get(`/orders/${orderId}`)
  return response.data
}

export async function retryOrderPayment(orderId, { simulateOutcome = 'SUCCESS' } = {}) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    `/orders/${orderId}/retry-payment`,
    { simulateOutcome },
    { headers }
  )
  return response.data
}

export async function cancelUnpaidOrder(orderId) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    `/orders/${orderId}/cancel-payment`,
    {},
    { headers }
  )
  return response.data
}

export async function cancelBeforeAcceptance(orderId) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    `/orders/${orderId}/cancel-before-acceptance`,
    {},
    { headers }
  )
  return response.data
}
