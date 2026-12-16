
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

  const response = await axiosClient.get(
    '/restaurants/search',
    { params }
  )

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
