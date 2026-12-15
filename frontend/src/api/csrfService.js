
import axiosClient from './axiosClient'

let csrfToken = null
let csrfHeaderName = 'X-CSRF-TOKEN'
let pendingRequest = null
let generation = 0

export async function getCsrfToken() {
  if (csrfToken) {
    return csrfToken
  }

  if (pendingRequest) {
    return pendingRequest
  }

  const currentGeneration = generation

  const request = axiosClient
    .get('/auth/csrf')
    .then(({ data }) => {
      const csrfData = data?.data

      if (
        !data?.success ||
        !csrfData?.token ||
        csrfData.headerName !== 'X-CSRF-TOKEN'
      ) {
        throw new Error('Invalid CSRF token response')
      }

      if (currentGeneration !== generation) {
        throw new Error('CSRF token request expired')
      }

      csrfToken = csrfData.token
      csrfHeaderName = csrfData.headerName

      return csrfToken
    })
    .finally(() => {
      if (pendingRequest === request) {
        pendingRequest = null
      }
    })

  pendingRequest = request

  return request
}

export function clearCsrfToken() {
  generation++
  csrfToken = null
  csrfHeaderName = 'X-CSRF-TOKEN'
  pendingRequest = null
}

export async function refreshCsrfToken() {
  clearCsrfToken()
  return getCsrfToken()
}

export async function getCsrfHeaders() {
  const token = await getCsrfToken()

  return {
    [csrfHeaderName]: token,
  }
}
