import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

export async function getOwnerOrders() {
  const response = await axiosClient.get('/owner/orders')
  return response.data
}

export async function getOwnerOrder(orderId) {
  const response = await axiosClient.get(`/owner/orders/${orderId}`)
  return response.data
}

async function ownerPost(path, body = {}) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(path, body, { headers })
  return response.data
}

export function acceptOwnerOrder(orderId) {
  return ownerPost(`/owner/orders/${orderId}/accept`)
}

export function rejectOwnerOrder(orderId, reason) {
  return ownerPost(`/owner/orders/${orderId}/reject`, { reason })
}

export function startOwnerPreparation(orderId) {
  return ownerPost(`/owner/orders/${orderId}/start-preparation`)
}

export function markOwnerOrderReady(orderId) {
  return ownerPost(`/owner/orders/${orderId}/ready`)
}

export function markOwnerOutForDelivery(orderId) {
  return ownerPost(`/owner/orders/${orderId}/out-for-delivery`)
}

export function confirmOwnerDelivery(orderId) {
  return ownerPost(`/owner/orders/${orderId}/delivered`)
}

export async function getRestaurantOperations() {
  const response = await axiosClient.get('/owner/orders/operations')
  return response.data
}

export async function updateKitchenCapacity(capacity) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    '/owner/orders/operations/capacity',
    { capacity },
    { headers }
  )
  return response.data
}

export async function updateKitchenBusyMode(busy) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    '/owner/orders/operations/busy-mode',
    { busy },
    { headers }
  )
  return response.data
}
