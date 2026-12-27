import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

function buildLocationParams({ pinCode, addressId } = {}) {
  const params = {}
  if (pinCode) {
    params.pinCode = pinCode
  }
  if (addressId !== null && addressId !== undefined) {
    params.addressId = addressId
  }
  return params
}

export async function getCart(location = {}) {
  const response = await axiosClient.get('/cart', {
    params: buildLocationParams(location),
  })
  return response.data
}

export async function validateCart(knownPrices = {}, location = {}) {
  const headers = await getCsrfHeaders()
  const payload = { knownPrices }
  if (location?.pinCode) {
    payload.deliveryPinCode = location.pinCode
  }
  if (location?.addressId !== null && location?.addressId !== undefined) {
    payload.deliveryAddressId = location.addressId
  }
  const response = await axiosClient.post('/cart/validate', payload, { headers })
  return response.data
}

export async function addCartItem({
  foodItemId,
  quantity = 1,
  replaceCart = false,
  expectedPrice = null,
  deliveryPinCode = null,
  deliveryAddressId = null,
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
  if (deliveryPinCode) {
    payload.deliveryPinCode = deliveryPinCode
  }
  if (deliveryAddressId !== null && deliveryAddressId !== undefined) {
    payload.deliveryAddressId = deliveryAddressId
  }

  const response = await axiosClient.post('/cart/items', payload, { headers })
  return response.data
}

export async function updateCartItemQuantity(
  itemId,
  quantity,
  { deliveryPinCode = null, deliveryAddressId = null } = {}
) {
  const headers = await getCsrfHeaders()
  const payload = { quantity }
  if (deliveryPinCode) {
    payload.deliveryPinCode = deliveryPinCode
  }
  if (deliveryAddressId !== null && deliveryAddressId !== undefined) {
    payload.deliveryAddressId = deliveryAddressId
  }
  const response = await axiosClient.put(`/cart/items/${itemId}`, payload, { headers })
  return response.data
}

export async function removeCartItem(itemId, location = {}) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete(`/cart/items/${itemId}`, {
    params: buildLocationParams(location),
    headers,
  })
  return response.data
}

export async function clearCart(location = {}) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete('/cart', {
    params: buildLocationParams(location),
    headers,
  })
  return response.data
}

export async function getCartSuggestions(location = {}) {
  const response = await axiosClient.get('/cart/suggestions', {
    params: buildLocationParams(location),
  })
  return response.data
}

export async function getLocationAlternatives(location = {}) {
  const response = await axiosClient.get('/cart/location-alternatives', {
    params: buildLocationParams(location),
  })
  return response.data
}

export async function replaceCartItem(
  itemId,
  replacementFoodItemId,
  { deliveryPinCode = null, deliveryAddressId = null } = {}
) {
  const headers = await getCsrfHeaders()
  const payload = { replacementFoodItemId }
  if (deliveryPinCode) {
    payload.deliveryPinCode = deliveryPinCode
  }
  if (deliveryAddressId !== null && deliveryAddressId !== undefined) {
    payload.deliveryAddressId = deliveryAddressId
  }
  const response = await axiosClient.post(`/cart/items/${itemId}/replace`, payload, { headers })
  return response.data
}
