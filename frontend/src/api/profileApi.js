import axiosClient from './axiosClient'
import { getCsrfHeaders } from './csrfService'

export async function getCustomerProfile() {
  const response = await axiosClient.get('/profile')
  return response.data
}

export async function updateAccountInfo({ fullName, phone }) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    '/profile',
    { fullName, phone },
    { headers }
  )
  return response.data
}

export async function changeCustomerPassword({ currentPassword, newPassword }) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    '/profile/password',
    { currentPassword, newPassword },
    { headers }
  )
  return response.data
}

export async function getSavedAddresses() {
  const response = await axiosClient.get('/profile/addresses')
  return response.data
}

export async function createSavedAddress(payload) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.post('/profile/addresses', payload, { headers })
  return response.data
}

export async function updateSavedAddress(addressId, payload) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.put(
    `/profile/addresses/${addressId}`,
    payload,
    { headers }
  )
  return response.data
}

export async function setDefaultSavedAddress(addressId) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.patch(
    `/profile/addresses/${addressId}/default`,
    {},
    { headers }
  )
  return response.data
}

export async function deleteSavedAddress(addressId) {
  const headers = await getCsrfHeaders()
  const response = await axiosClient.delete(`/profile/addresses/${addressId}`, {
    headers,
  })
  return response.data
}
