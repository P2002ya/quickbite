import {
  createContext,
  useCallback,
  useEffect,
  useRef,
  useState,
} from 'react'

import { getSavedAddresses } from '../api/profileApi'
import { searchRestaurants } from '../api/restaurantApi'
import useAuth from '../hooks/useAuth'

export const LocationContext = createContext(null)

export const DELIVERY_LOCATION_STORAGE_KEY = 'qb_delivery_location'
const VALID_PIN_PATTERN = /^[1-9][0-9]{5}$/

export const EMPTY_DELIVERY_LOCATION = {
  pinCode: '',
  city: '',
  label: '',
  addressId: null,
  source: 'NONE',
}

export function isValidIndianPinCode(value) {
  return VALID_PIN_PATTERN.test(String(value || '').trim())
}

function readStoredManualLocation() {
  try {
    const raw = localStorage.getItem(DELIVERY_LOCATION_STORAGE_KEY)
    if (!raw) return EMPTY_DELIVERY_LOCATION
    const parsed = JSON.parse(raw)
    const pin = String(parsed?.pinCode || '').trim()
    if (!isValidIndianPinCode(pin)) {
      localStorage.removeItem(DELIVERY_LOCATION_STORAGE_KEY)
      return EMPTY_DELIVERY_LOCATION
    }
    return {
      pinCode: pin,
      city: typeof parsed?.city === 'string' ? parsed.city.trim().slice(0, 60) : '',
      label: '',
      addressId: null,
      source: 'MANUAL',
    }
  } catch {
    return EMPTY_DELIVERY_LOCATION
  }
}

function persistManualLocation(pinCode, city) {
  try {
    // Only persist non-sensitive delivery PIN and optional display city
    localStorage.setItem(
      DELIVERY_LOCATION_STORAGE_KEY,
      JSON.stringify({
        pinCode,
        city: city ? String(city).trim().slice(0, 60) : '',
      })
    )
  } catch {
    // Ignore storage quota errors
  }
}

function clearStoredManualLocation() {
  try {
    localStorage.removeItem(DELIVERY_LOCATION_STORAGE_KEY)
  } catch {
    // Ignore storage errors
  }
}

export function LocationProvider({ children }) {
  const { user, isAuthenticated, isCustomer, loading: authLoading } = useAuth()

  const [location, setLocation] = useState(() => readStoredManualLocation())
  const [savedAddresses, setSavedAddresses] = useState([])
  const [addressesLoading, setAddressesLoading] = useState(false)
  const [addressesError, setAddressesError] = useState('')

  const [serviceableCount, setServiceableCount] = useState(null)
  const [checkingServiceability, setCheckingServiceability] = useState(false)
  const [serviceabilityError, setServiceabilityError] = useState('')
  const [locationNotice, setLocationNotice] = useState('')
  const [selectorOpen, setSelectorOpen] = useState(false)

  const locationRef = useRef(location)
  locationRef.current = location

  const prevUserIdRef = useRef(undefined)
  const serviceCheckVersionRef = useRef(0)
  const addressFetchVersionRef = useRef(0)

  const checkPinCoverage = useCallback(async (pinCode) => {
    const cleanPin = String(pinCode || '').trim()
    const version = ++serviceCheckVersionRef.current

    if (!isValidIndianPinCode(cleanPin)) {
      setServiceableCount(null)
      setServiceabilityError('')
      setCheckingServiceability(false)
      return null
    }

    setCheckingServiceability(true)
    setServiceabilityError('')
    try {
      const response = await searchRestaurants({ pinCode: cleanPin })
      if (version !== serviceCheckVersionRef.current) {
        return null
      }
      const list = response?.success && Array.isArray(response.data) ? response.data : []
      setServiceableCount(list.length)
      return list.length
    } catch (err) {
      if (version !== serviceCheckVersionRef.current) {
        return null
      }
      setServiceableCount(null)
      setServiceabilityError(
        err.response?.data?.message || 'Unable to verify serviceability for this PIN right now.'
      )
      return null
    } finally {
      if (version === serviceCheckVersionRef.current) {
        setCheckingServiceability(false)
      }
    }
  }, [])

  const applyManualLocation = useCallback(
    async ({ pinCode, city = '' }) => {
      const cleanPin = String(pinCode || '').trim()
      const cleanCity = String(city || '').trim().slice(0, 60)

      if (!isValidIndianPinCode(cleanPin)) {
        return {
          ok: false,
          error: 'Enter a valid 6-digit Indian PIN code (e.g. 411004).',
          count: null,
        }
      }

      const nextLocation = {
        pinCode: cleanPin,
        city: cleanCity,
        label: '',
        addressId: null,
        source: 'MANUAL',
      }
      setLocationNotice('')
      setLocation(nextLocation)
      locationRef.current = nextLocation
      persistManualLocation(cleanPin, cleanCity)

      const count = await checkPinCoverage(cleanPin)
      return { ok: true, count, pinCode: cleanPin }
    },
    [checkPinCoverage]
  )

  const selectSavedAddress = useCallback(
    async (address) => {
      if (!isAuthenticated || !isCustomer) {
        return { ok: false, error: 'Sign in as a customer to use saved addresses.' }
      }
      if (!address || !address.deliveryComplete || !isValidIndianPinCode(address.pinCode)) {
        return {
          ok: false,
          error: 'This saved address is missing a valid 6-digit delivery PIN code.',
        }
      }

      const nextLocation = {
        pinCode: String(address.pinCode).trim(),
        city: address.city ? String(address.city).trim() : '',
        label: address.label || 'HOME',
        addressId: address.id,
        source: 'SAVED_ADDRESS',
      }
      clearStoredManualLocation()
      setLocationNotice('')
      setLocation(nextLocation)
      locationRef.current = nextLocation

      const count = await checkPinCoverage(nextLocation.pinCode)
      return { ok: true, count, pinCode: nextLocation.pinCode }
    },
    [checkPinCoverage, isAuthenticated, isCustomer]
  )

  const clearLocation = useCallback(() => {
    serviceCheckVersionRef.current++
    clearStoredManualLocation()
    setLocationNotice('')
    setLocation(EMPTY_DELIVERY_LOCATION)
    locationRef.current = EMPTY_DELIVERY_LOCATION
    setServiceableCount(null)
    setServiceabilityError('')
    setCheckingServiceability(false)
  }, [])

  const syncSavedAddresses = useCallback(
    async ({ applyDefaultIfEmpty = false, editedAddress = null, deletedAddressId = null } = {}) => {
      if (!isAuthenticated || !isCustomer) {
        setSavedAddresses([])
        setAddressesError('')
        setAddressesLoading(false)
        return []
      }

      const version = ++addressFetchVersionRef.current
      setAddressesLoading(true)
      setAddressesError('')

      try {
        const response = await getSavedAddresses()
        if (version !== addressFetchVersionRef.current) {
          return []
        }

        const list = response?.success && Array.isArray(response.data) ? response.data : []
        setSavedAddresses(list)

        const currentLoc = locationRef.current
        if (currentLoc?.source === 'SAVED_ADDRESS' && currentLoc.addressId) {
          const matchingFresh = list.find((a) => a.id === currentLoc.addressId)
          if (
            (deletedAddressId !== null && currentLoc.addressId === deletedAddressId) ||
            !matchingFresh
          ) {
            serviceCheckVersionRef.current++
            setLocation(EMPTY_DELIVERY_LOCATION)
            locationRef.current = EMPTY_DELIVERY_LOCATION
            setServiceableCount(null)
            setServiceabilityError('')
            setLocationNotice(
              'Your selected delivery address was deleted and is no longer available. Please choose another delivery location.'
            )
          } else if (
            editedAddress?.id === currentLoc.addressId ||
            matchingFresh.pinCode !== currentLoc.pinCode ||
            matchingFresh.city !== currentLoc.city ||
            matchingFresh.label !== currentLoc.label
          ) {
            if (matchingFresh.deliveryComplete && isValidIndianPinCode(matchingFresh.pinCode)) {
              const refreshedLoc = {
                pinCode: String(matchingFresh.pinCode).trim(),
                city: matchingFresh.city ? String(matchingFresh.city).trim() : '',
                label: matchingFresh.label || 'HOME',
                addressId: matchingFresh.id,
                source: 'SAVED_ADDRESS',
              }
              setLocation(refreshedLoc)
              locationRef.current = refreshedLoc
              checkPinCoverage(refreshedLoc.pinCode)
            } else {
              serviceCheckVersionRef.current++
              setLocation(EMPTY_DELIVERY_LOCATION)
              locationRef.current = EMPTY_DELIVERY_LOCATION
              setServiceableCount(null)
              setLocationNotice(
                'Your selected delivery address is incomplete. Please select a valid delivery location.'
              )
            }
          }
        } else if (applyDefaultIfEmpty && !currentLoc?.pinCode) {
          const defaultComplete = list.find(
            (addr) => addr.defaultAddress && addr.deliveryComplete && isValidIndianPinCode(addr.pinCode)
          )
          if (defaultComplete) {
            const nextLocation = {
              pinCode: String(defaultComplete.pinCode).trim(),
              city: defaultComplete.city ? String(defaultComplete.city).trim() : '',
              label: defaultComplete.label || 'HOME',
              addressId: defaultComplete.id,
              source: 'SAVED_ADDRESS',
            }
            setLocation(nextLocation)
            locationRef.current = nextLocation
            checkPinCoverage(nextLocation.pinCode)
          }
        }

        return list
      } catch (err) {
        if (version !== addressFetchVersionRef.current) {
          return []
        }
        setAddressesError(err.response?.data?.message || 'Unable to load saved addresses.')
        return []
      } finally {
        if (version === addressFetchVersionRef.current) {
          setAddressesLoading(false)
        }
      }
    },
    [checkPinCoverage, isAuthenticated, isCustomer]
  )

  const loadCustomerAddresses = useCallback(
    (opts = {}) => syncSavedAddresses(opts),
    [syncSavedAddresses]
  )

  // Verify stored PIN coverage cleanly on initial mount
  useEffect(() => {
    if (locationRef.current?.pinCode) {
      checkPinCoverage(locationRef.current.pinCode)
    }
  }, [checkPinCoverage])

  // Synchronize auth state changes safely without leaking saved addresses across users or logout
  useEffect(() => {
    if (authLoading) return

    const currentUserId = isAuthenticated && user?.id ? user.id : null
    const prevUserId = prevUserIdRef.current
    const userChanged = prevUserId !== undefined && prevUserId !== currentUserId
    prevUserIdRef.current = currentUserId

    if (userChanged && locationRef.current?.source === 'SAVED_ADDRESS') {
      serviceCheckVersionRef.current++
      setLocationNotice('')
      setLocation(EMPTY_DELIVERY_LOCATION)
      locationRef.current = EMPTY_DELIVERY_LOCATION
      setServiceableCount(null)
      setServiceabilityError('')
    }

    if (!isAuthenticated || !isCustomer) {
      addressFetchVersionRef.current++
      setLocationNotice('')
      setSavedAddresses([])
      setAddressesError('')
      setAddressesLoading(false)
      return
    }

    loadCustomerAddresses({ applyDefaultIfEmpty: true })
  }, [authLoading, isAuthenticated, isCustomer, user?.id, loadCustomerAddresses])

  const openSelector = useCallback(() => {
    setSelectorOpen(true)
  }, [])

  const closeSelector = useCallback(() => {
    setSelectorOpen(false)
  }, [])

  const clearLocationNotice = useCallback(() => {
    setLocationNotice('')
  }, [])

  const refreshSavedAddresses = useCallback(
    () => syncSavedAddresses({ applyDefaultIfEmpty: false }),
    [syncSavedAddresses]
  )

  const hasIncompleteDefaultAddress = savedAddresses.some(
    (addr) => addr.defaultAddress && !addr.deliveryComplete
  )

  return (
    <LocationContext.Provider
      value={{
        location,
        hasLocation: Boolean(location?.pinCode),
        savedAddresses,
        addressesLoading,
        addressesError,
        hasIncompleteDefaultAddress,
        serviceableCount,
        checkingServiceability,
        serviceabilityError,
        locationNotice,
        clearLocationNotice,
        selectorOpen,
        openSelector,
        closeSelector,
        applyManualLocation,
        selectSavedAddress,
        clearLocation,
        syncSavedAddresses,
        refreshSavedAddresses,
      }}
    >
      {children}
    </LocationContext.Provider>
  )
}
