import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

export async function getCart() {
  const response = await axiosClient.get('/cart')
  return response.data
}

export async function validateCart(knownPrices = {}) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    '/cart/validate',
    { knownPrices },
    { headers }
  )
  return response.data
}

export async function addCartItem({
  foodItemId,
  quantity = 1,
  replaceCart = false,
  expectedPrice = null,
}) {
  const headers = await getCsrfHeaders()
  const payload = {
    foodItemId,
    quantity,
    replaceCart,
  }

  if (expectedPrice !== null && expectedPrice !== undefined) {
    payload.expectedPrice = expectedPrice
  }

  const response = await axiosClient.post('/cart/items', payload, { headers })
  return response.data
}

export async function updateCartItemQuantity(itemId, quantity) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.put(
    `/cart/items/${itemId}`,
    { quantity },
    { headers }
  )
  return response.data
}

export async function removeCartItem(itemId) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete(`/cart/items/${itemId}`, { headers })
  return response.data
}

export async function clearCart() {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete('/cart', { headers })
  return response.data
}

export async function getCartSuggestions() {
  const response = await axiosClient.get('/cart/suggestions')
  return response.data
}

export async function replaceCartItem(itemId, replacementFoodItemId) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    `/cart/items/${itemId}/replace`,
    { replacementFoodItemId },
    { headers }
  )
  return response.data
}
