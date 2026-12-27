import axiosClient from './axiosClient'

// CUSTOMER-only saved address lookup (read-only for Phase 9B)
export async function getSavedAddresses() {
  const response = await axiosClient.get('/profile/addresses')
  return response.data
}

export async function getCustomerProfile() {
  const response = await axiosClient.get('/profile')
  return response.data
}
