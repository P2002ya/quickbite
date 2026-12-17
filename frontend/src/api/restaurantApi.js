
import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

// ============================================
// PUBLIC RESTAURANT APIs
// No login required
// ============================================

// GET /api/restaurants
// Fetch all currently open restaurants.
export async function getOpenRestaurants() {
  const response = await axiosClient.get('/restaurants')

  return response.data
}

// GET /api/restaurants/search
// Search open restaurants using optional filters.
export async function searchRestaurants({
  name = '',
  city = '',
  cuisineType = '',
  pinCode = '',
} = {}) {
  const params = {}

  if (name.trim()) {
    params.name = name.trim()
  }

  if (city.trim()) {
    params.city = city.trim()
  }

  if (cuisineType.trim()) {
    params.cuisineType = cuisineType.trim()
  }

  if (String(pinCode).trim()) {
    params.pinCode = String(pinCode).trim()
  }

  const response = await axiosClient.get(
    '/restaurants/search',
    { params }
  )

  return response.data
}

export async function getRestaurantServiceAreas(id) {
  const response = await axiosClient.get(`/restaurants/${id}/service-areas`)
  return response.data
}

export async function checkRestaurantServiceability(id, pinCode) {
  const response = await axiosClient.get(`/restaurants/${id}/serviceability`, {
    params: { pinCode: String(pinCode).trim() },
  })
  return response.data
}

// GET /api/restaurants/{id}
// Fetch one restaurant by its ID.
export async function getRestaurantById(id) {
  const response = await axiosClient.get(
    `/restaurants/${id}`
  )

  return response.data
}

// ============================================
// ADMIN RESTAURANT APIs
// ADMIN role and authenticated session required
// ============================================

// GET /api/admin/restaurants
// Fetch every restaurant, including closed ones.
export async function getAdminRestaurants() {
  const response = await axiosClient.get(
    '/admin/restaurants'
  )

  return response.data
}

// GET /api/admin/restaurants/{id}
export async function getAdminRestaurantById(id) {
  const response = await axiosClient.get(
    `/admin/restaurants/${id}`
  )

  return response.data
}

// POST /api/admin/restaurants
// Create a restaurant.
export async function createRestaurant(restaurantData) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.post(
    '/admin/restaurants',
    restaurantData,
    { headers }
  )

  return response.data
}

// PUT /api/admin/restaurants/{id}
// Update restaurant details.
export async function updateRestaurant(
  id,
  restaurantData
) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.put(
    `/admin/restaurants/${id}`,
    restaurantData,
    { headers }
  )

  return response.data
}

// PATCH /api/admin/restaurants/{id}/status
// Open or close a restaurant.
export async function updateRestaurantStatus(
  id,
  open
) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.patch(
    `/admin/restaurants/${id}/status`,
    { open },
    { headers }
  )

  return response.data
}

// PATCH /api/admin/restaurants/{id}/approve
export async function approveRestaurant(id) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.patch(
    `/admin/restaurants/${id}/approve`,
    null,
    { headers }
  )

  return response.data
}

// PATCH /api/admin/restaurants/{id}/reject
export async function rejectRestaurant(id, reason) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.patch(
    `/admin/restaurants/${id}/reject`,
    { reason },
    { headers }
  )

  return response.data
}

// PATCH /api/admin/restaurants/{id}/suspension
export async function updateRestaurantSuspension(
  id,
  active,
  reason = ''
) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.patch(
    `/admin/restaurants/${id}/suspension`,
    { active, reason },
    { headers }
  )

  return response.data
}

// GET /api/admin/users
export async function getAdminUsers() {
  const response = await axiosClient.get('/admin/users')

  return response.data
}

// PATCH /api/admin/users/{id}/status
export async function updateUserAccountStatus(id, active) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.patch(
    `/admin/users/${id}/status`,
    { active },
    { headers }
  )

  return response.data
}

// ============================================
// RESTAURANT OWNER APIs
// RESTAURANT_OWNER role and authenticated session required
// ============================================

export async function getOwnerRestaurant() {
  const response = await axiosClient.get('/owner/restaurant')

  return response.data
}

export async function onboardOwnerRestaurant(restaurantData) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.post(
    '/owner/restaurant',
    restaurantData,
    { headers }
  )

  return response.data
}

export async function updateOwnerRestaurant(restaurantData) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.put(
    '/owner/restaurant',
    restaurantData,
    { headers }
  )

  return response.data
}

export async function updateOwnerRestaurantStatus(open) {
  const headers = await getCsrfHeaders()

  const response = await axiosClient.patch(
    '/owner/restaurant/status',
    { open },
    { headers }
  )

  return response.data
}

export async function getOwnerServiceAreas() {
  const response = await axiosClient.get('/owner/service-areas')
  return response.data
}

export async function addOwnerServiceArea(data) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post('/owner/service-areas', data, { headers })
  return response.data
}

export async function updateOwnerServiceAreaStatus(id, active) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    `/owner/service-areas/${id}/status`,
    { active },
    { headers }
  )
  return response.data
}

export async function deleteOwnerServiceArea(id) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete(`/owner/service-areas/${id}`, { headers })
  return response.data
}

export async function getAdminServiceAreas(restaurantId) {
  const response = await axiosClient.get(`/admin/restaurants/${restaurantId}/service-areas`)
  return response.data
}

export async function addAdminServiceArea(restaurantId, data) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    `/admin/restaurants/${restaurantId}/service-areas`,
    data,
    { headers }
  )
  return response.data
}

export async function updateAdminServiceAreaStatus(areaId, active) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    `/admin/service-areas/${areaId}/status`,
    { active },
    { headers }
  )
  return response.data
}
