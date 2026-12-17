import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

export async function getActiveCategories() {
  const response = await axiosClient.get('/categories')
  return response.data
}

export async function getAdminCategories() {
  const response = await axiosClient.get('/admin/categories')
  return response.data
}

export async function createCategory(categoryData) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post(
    '/admin/categories',
    categoryData,
    { headers }
  )
  return response.data
}

export async function updateCategory(id, categoryData) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.put(
    `/admin/categories/${id}`,
    categoryData,
    { headers }
  )
  return response.data
}

export async function updateCategoryStatus(id, active) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    `/admin/categories/${id}/status`,
    { active },
    { headers }
  )
  return response.data
}
