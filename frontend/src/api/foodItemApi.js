import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

// ============================================
// PUBLIC FOOD & MENU APIs
// ============================================

export async function searchFoodItems({
  query = '',
  categoryId = '',
  vegetarian = '',
  minPrice = '',
  maxPrice = '',
  pinCode = '',
} = {}) {
  const params = {}

  if (query.trim()) params.query = query.trim()
  if (categoryId) params.categoryId = categoryId
  if (vegetarian === true || vegetarian === false || vegetarian === 'true' || vegetarian === 'false') {
    params.vegetarian = vegetarian
  }
  if (minPrice !== '' && minPrice !== null && minPrice !== undefined) {
    params.minPrice = minPrice
  }
  if (maxPrice !== '' && maxPrice !== null && maxPrice !== undefined) {
    params.maxPrice = maxPrice
  }
  if (String(pinCode).trim()) params.pinCode = String(pinCode).trim()

  const response = await axiosClient.get('/food-items/search', { params })
  return response.data
}

export async function getRestaurantMenu(
  restaurantId,
  { categoryId = '', vegetarian = '', maxPrice = '', search = '', includeUnavailable = false } = {}
) {
  const params = {}

  if (categoryId) params.categoryId = categoryId
  if (vegetarian === true || vegetarian === false || vegetarian === 'true' || vegetarian === 'false') {
    params.vegetarian = vegetarian
  }
  if (maxPrice !== '' && maxPrice !== null && maxPrice !== undefined) {
    params.maxPrice = maxPrice
  }
  if (search.trim()) params.search = search.trim()
  if (includeUnavailable) params.includeUnavailable = true

  const response = await axiosClient.get(`/restaurants/${restaurantId}/menu`, { params })
  return response.data
}

// ============================================
// OWNER MENU APIs
// ============================================

export async function getOwnerMenu() {
  const response = await axiosClient.get('/owner/menu')
  return response.data
}

export async function createOwnerFoodItem(data) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post('/owner/menu', data, { headers })
  return response.data
}

export async function updateOwnerFoodItem(id, data) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.put(`/owner/menu/${id}`, data, { headers })
  return response.data
}

export async function updateOwnerFoodItemAvailability(id, available) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    `/owner/menu/${id}/availability`,
    { available },
    { headers }
  )
  return response.data
}

export async function deleteOwnerFoodItem(id) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete(`/owner/menu/${id}`, { headers })
  return response.data
}

// ============================================
// ADMIN MENU APIs
// ============================================

export async function getAdminRestaurantMenu(restaurantId) {
  const response = await axiosClient.get(`/admin/restaurants/${restaurantId}/menu`)
  return response.data
}

export async function createAdminFoodItem(restaurantId, data) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    `/admin/restaurants/${restaurantId}/menu`,
    data,
    { headers }
  )
  return response.data
}

export async function updateAdminFoodItem(id, data) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.put(`/admin/menu/${id}`, data, { headers })
  return response.data
}

export async function updateAdminFoodItemAvailability(id, available) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    `/admin/menu/${id}/availability`,
    { available },
    { headers }
  )
  return response.data
}
