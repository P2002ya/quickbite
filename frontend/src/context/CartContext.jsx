import {
  createContext,
  useCallback,
  useEffect,
  useRef,
  useState,
} from 'react'

import {
  addCartItem,
  clearCart as clearCartApi,
  getCart,
  getCartSuggestions,
  getLocationAlternatives,
  removeCartItem,
  replaceCartItem,
  updateCartItemQuantity,
  validateCart,
} from '../api/cartApi'
import { clearCsrfToken } from '../api/csrfService'
import useAuth from '../hooks/useAuth'
import useDeliveryLocation from '../hooks/useDeliveryLocation'

export const CartContext = createContext(null)

export const PENDING_CART_STORAGE_KEY = 'qb_pending_cart_item'
export const PENDING_CART_TTL_MS = 30 * 60 * 1000

const AUTH_OR_SYSTEM_PATHS = ['/login', '/register', '/register-owner', '/unauthorized']

export function isSafeInternalPath(path) {
  if (typeof path !== 'string') return false
  const trimmed = path.trim()
  if (!trimmed.startsWith('/') || trimmed.startsWith('//') || trimmed.startsWith('/\\')) {
    return false
  }
  const pathname = trimmed.split('?')[0].split('#')[0]
  return !AUTH_OR_SYSTEM_PATHS.some(
    (blocked) => pathname === blocked || pathname.startsWith(`${blocked}/`)
  )
}

export function clearPendingCartIntent() {
  try {
    sessionStorage.removeItem(PENDING_CART_STORAGE_KEY)
  } catch {
    // Ignore storage access errors
  }
}

export function readPendingCartIntent() {
  try {
    const raw = sessionStorage.getItem(PENDING_CART_STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    const id = Number(parsed?.id)
    const expiresAt = Number(parsed?.expiresAt)
    if (!Number.isSafeInteger(id) || id <= 0 || !Number.isFinite(expiresAt) || Date.now() > expiresAt) {
      sessionStorage.removeItem(PENDING_CART_STORAGE_KEY)
      return null
    }
    return {
      id,
      name: typeof parsed?.name === 'string' ? parsed.name : 'Dish',
      price: parsed?.price,
      quantity:
        Number.isSafeInteger(Number(parsed?.quantity)) && Number(parsed.quantity) > 0
          ? Math.min(Number(parsed.quantity), 20)
          : 1,
      returnTo: isSafeInternalPath(parsed?.returnTo) ? parsed.returnTo : '/',
      expiresAt,
    }
  } catch {
    clearPendingCartIntent()
    return null
  }
}

export function savePendingCartIntent({ id, name, price, quantity = 1, returnTo = '/' }) {
  const numericId = Number(id)
  if (!Number.isSafeInteger(numericId) || numericId <= 0) return
  try {
    sessionStorage.setItem(
      PENDING_CART_STORAGE_KEY,
      JSON.stringify({
        id: numericId,
        name: typeof name === 'string' ? name : 'Dish',
        price,
        quantity: Math.min(Math.max(Number(quantity) || 1, 1), 20),
        returnTo: isSafeInternalPath(returnTo) ? returnTo : '/',
        expiresAt: Date.now() + PENDING_CART_TTL_MS,
      })
    )
  } catch {
    // Ignore storage access errors
  }
}

const emptyCartState = {
  cartId: null,
  restaurantId: null,
  restaurantName: null,
  restaurantCity: null,
  restaurantOpen: null,
  restaurantActive: null,
  restaurantApprovalStatus: null,
  deliveryFee: 0,
  subtotal: 0,
  totalAmount: 0,
  itemCount: 0,
  distinctItemCount: 0,
  empty: true,
  checkoutReady: false,
  deliveryPinCode: null,
  locationServiceable: false,
  serviceAreaName: null,
  incompatibilityReason: null,
  warnings: [],
  items: [],
}

export function CartProvider({ children }) {
  const { isAuthenticated, isCustomer, loading: authLoading } = useAuth()
  const { location, addressesLoading, openSelector } = useDeliveryLocation()

  const activePin = location?.pinCode || ''
  const activeAddressId =
    location?.source === 'SAVED_ADDRESS' && location?.addressId ? location.addressId : null

  const [cart, setCart] = useState(emptyCartState)
  const [loading, setLoading] = useState(false)
  const [mutating, setMutating] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [conflict, setConflict] = useState(null)
  const [suggestions, setSuggestions] = useState([])
  const [locationAlternatives, setLocationAlternatives] = useState([])

  const knownPricesRef = useRef({})
  const cartRef = useRef(emptyCartState)
  cartRef.current = cart

  const resumingPendingRef = useRef(false)
  const pendingPinPromptedRef = useRef(false)
  const cartSyncSeqRef = useRef(0)

  const recordKnownPrices = useCallback((items = []) => {
    items.forEach((item) => {
      if (item?.foodItemId && item?.unitPrice !== undefined && item?.unitPrice !== null) {
        knownPricesRef.current[item.foodItemId] = item.unitPrice
      }
    })
  }, [])

  const applyCartResponse = useCallback(
    (response) => {
      if (!response?.success || !response?.data) {
        throw new Error('Invalid cart response.')
      }
      setCart(response.data)
      cartRef.current = response.data
      if (Array.isArray(response.data.items)) {
        recordKnownPrices(response.data.items)
      }
      if (response.data.empty || response.data.checkoutReady) {
        setSuggestions([])
        setLocationAlternatives([])
      }
      return response.data
    },
    [recordKnownPrices]
  )

  const loadSuggestions = useCallback(
    async (seqCheck = null) => {
      if (!isAuthenticated || !isCustomer) {
        setSuggestions([])
        return []
      }
      try {
        const response = await getCartSuggestions({
          pinCode: activePin || null,
          addressId: activeAddressId,
        })
        if (seqCheck !== null && seqCheck !== cartSyncSeqRef.current) {
          return []
        }
        if (response?.success && Array.isArray(response.data)) {
          setSuggestions(response.data)
          return response.data
        }
      } catch {
        // Non-fatal; Cart Guardian warnings still guide customer
      }
      if (seqCheck === null || seqCheck === cartSyncSeqRef.current) {
        setSuggestions([])
      }
      return []
    },
    [activeAddressId, activePin, isAuthenticated, isCustomer]
  )

  const loadLocationAlternatives = useCallback(
    async (seqCheck = null) => {
      if (!isAuthenticated || !isCustomer || !activePin) {
        setLocationAlternatives([])
        return []
      }
      try {
        const response = await getLocationAlternatives({
          pinCode: activePin,
          addressId: activeAddressId,
        })
        if (seqCheck !== null && seqCheck !== cartSyncSeqRef.current) {
          return []
        }
        if (response?.success && Array.isArray(response.data)) {
          setLocationAlternatives(response.data)
          return response.data
        }
      } catch {
        // Non-fatal
      }
      if (seqCheck === null || seqCheck === cartSyncSeqRef.current) {
        setLocationAlternatives([])
      }
      return []
    },
    [activeAddressId, activePin, isAuthenticated, isCustomer]
  )

  const refreshCart = useCallback(async () => {
    if (!isAuthenticated || !isCustomer) {
      setCart(emptyCartState)
      setSuggestions([])
      setLocationAlternatives([])
      return emptyCartState
    }

    const seq = ++cartSyncSeqRef.current
    setLoading(true)
    setError('')
    try {
      const response = await getCart({
        pinCode: activePin || null,
        addressId: activeAddressId,
      })
      if (seq !== cartSyncSeqRef.current) {
        return null
      }
      const loaded = applyCartResponse(response)
      if (!loaded.empty && activePin && !loaded.locationServiceable) {
        setSuggestions([])
        await loadLocationAlternatives(seq)
      } else if (!loaded.empty && !loaded.checkoutReady) {
        setLocationAlternatives([])
        await loadSuggestions(seq)
      } else {
        setSuggestions([])
        setLocationAlternatives([])
      }
      return loaded
    } catch (err) {
      if (seq !== cartSyncSeqRef.current) {
        return null
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to load shopping cart.'
      setError(message)
      return null
    } finally {
      if (seq === cartSyncSeqRef.current) {
        setLoading(false)
      }
    }
  }, [
    activeAddressId,
    activePin,
    applyCartResponse,
    isAuthenticated,
    isCustomer,
    loadLocationAlternatives,
    loadSuggestions,
  ])

  const validateCartWithGuardian = useCallback(async () => {
    if (!isAuthenticated || !isCustomer) {
      setCart(emptyCartState)
      setSuggestions([])
      setLocationAlternatives([])
      return emptyCartState
    }

    const seq = ++cartSyncSeqRef.current
    setLoading(true)
    setError('')
    try {
      const response = await validateCart(knownPricesRef.current, {
        pinCode: activePin || null,
        addressId: activeAddressId,
      })
      if (seq !== cartSyncSeqRef.current) {
        return null
      }
      const evaluated = applyCartResponse(response)
      if (!evaluated.empty && activePin && !evaluated.locationServiceable) {
        setSuggestions([])
        await loadLocationAlternatives(seq)
      } else if (!evaluated.empty && !evaluated.checkoutReady) {
        setLocationAlternatives([])
        await loadSuggestions(seq)
      } else {
        setSuggestions([])
        setLocationAlternatives([])
      }
      return evaluated
    } catch (err) {
      if (seq !== cartSyncSeqRef.current) {
        return null
      }
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to validate shopping cart.'
      setError(message)
      return null
    } finally {
      if (seq === cartSyncSeqRef.current) {
        setLoading(false)
      }
    }
  }, [
    activeAddressId,
    activePin,
    applyCartResponse,
    isAuthenticated,
    isCustomer,
    loadLocationAlternatives,
    loadSuggestions,
  ])

  const rememberDisplayedDish = useCallback((item) => {
    if (item?.id && item?.price !== undefined && item?.price !== null) {
      knownPricesRef.current[item.id] = item.price
    }
  }, [])

  const addItem = useCallback(
    async (item, quantity = 1, options = {}) => {
      if (!isAuthenticated || !isCustomer) {
        throw new Error('CUSTOMER_AUTH_REQUIRED')
      }

      if (!activePin) {
        setError('Select a 6-digit delivery PIN code before adding items to your cart.')
        openSelector()
        return { status: 'PIN_REQUIRED' }
      }

      rememberDisplayedDish(item)
      setMutating(true)
      setError('')
      setNotice('')

      try {
        const response = await addCartItem({
          foodItemId: item.id,
          quantity,
          replaceCart: Boolean(options.replaceCart),
          expectedPrice: item.price,
          deliveryPinCode: activePin,
          deliveryAddressId: activeAddressId,
        })

        const updated = applyCartResponse(response)
        setConflict(null)
        setNotice(`${item.name || 'Item'} added to your cart.`)
        return { status: 'ADDED', cart: updated }
      } catch (err) {
        const status = err.response?.status
        const errData = err.response?.data?.data
        const reasonCode = errData?.reasonCode

        if (status === 409 && reasonCode === 'RESTAURANT_CONFLICT' && errData?.requestedRestaurantId) {
          setConflict({
            item,
            quantity,
            details: errData,
            message: err.response.data.message,
          })
          return { status: 'CONFLICT', details: errData }
        }

        if (status === 409 && reasonCode === 'LOCATION_NOT_SERVICEABLE') {
          const message =
            err.response?.data?.message ||
            `This restaurant does not deliver to PIN ${activePin}.`
          setError(message)
          return { status: 'LOCATION_CONFLICT', message, details: errData }
        }

        if (status === 403) {
          clearCsrfToken()
        }

        const message =
          err.response?.data?.message || err.message || 'Unable to add item to cart.'
        setError(message)
        return { status: 'ERROR', message }
      } finally {
        setMutating(false)
      }
    },
    [activeAddressId, activePin, applyCartResponse, isAuthenticated, isCustomer, openSelector, rememberDisplayedDish]
  )

  useEffect(() => {
    if (authLoading) return

    if (!isAuthenticated || !isCustomer) {
      if (isAuthenticated && !isCustomer) {
        clearPendingCartIntent()
      }
      pendingPinPromptedRef.current = false
      cartSyncSeqRef.current++
      knownPricesRef.current = {}
      setCart(emptyCartState)
      setConflict(null)
      setSuggestions([])
      setLocationAlternatives([])
      setError('')
      setNotice('')
      return
    }

    if (addressesLoading) {
      return
    }

    validateCartWithGuardian().then(async () => {
      if (resumingPendingRef.current) return
      const pending = readPendingCartIntent()
      if (!pending) return

      if (!activePin) {
        if (!pendingPinPromptedRef.current) {
          pendingPinPromptedRef.current = true
          setNotice(`Select your 6-digit delivery PIN to add ${pending.name} to your cart.`)
          openSelector()
        }
        return
      }

      // Consume pending intent right before mutating to avoid duplicate additions
      clearPendingCartIntent()
      pendingPinPromptedRef.current = false
      resumingPendingRef.current = true
      try {
        await addItem(pending, pending.quantity || 1)
      } finally {
        resumingPendingRef.current = false
      }
    })
  }, [
    activePin,
    activeAddressId,
    addItem,
    addressesLoading,
    authLoading,
    isAuthenticated,
    isCustomer,
    openSelector,
    validateCartWithGuardian,
  ])

  useEffect(() => {
    if (!notice && !error) return undefined
    const timer = setTimeout(() => {
      setNotice('')
      setError('')
    }, 5000)
    return () => clearTimeout(timer)
  }, [notice, error])

  async function confirmRestaurantSwitch() {
    if (!conflict) return null
    const { item, quantity } = conflict
    return addItem(item, quantity, { replaceCart: true })
  }

  function cancelRestaurantSwitch() {
    setConflict(null)
  }

  async function updateQuantity(cartItemId, quantity) {
    const existingItem = (cartRef.current?.items || []).find((i) => i.id === cartItemId)
    const isIncrease = existingItem ? quantity > existingItem.quantity : true

    if (isIncrease && !activePin) {
      setError('Select a 6-digit delivery PIN code before increasing cart quantities.')
      openSelector()
      return null
    }

    setMutating(true)
    setError('')
    setNotice('')
    try {
      const response = await updateCartItemQuantity(cartItemId, quantity, {
        deliveryPinCode: activePin || null,
        deliveryAddressId: activeAddressId,
      })
      const updated = applyCartResponse(response)
      if (!updated.empty && activePin && !updated.locationServiceable) {
        await loadLocationAlternatives()
      } else if (!updated.empty && !updated.checkoutReady) {
        await loadSuggestions()
      }
      setNotice('Cart quantity updated.')
      return updated
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to update quantity.'
      setError(message)
      return null
    } finally {
      setMutating(false)
    }
  }

  async function removeItem(cartItemId) {
    setMutating(true)
    setError('')
    setNotice('')
    try {
      const response = await removeCartItem(cartItemId, {
        pinCode: activePin || null,
        addressId: activeAddressId,
      })
      const updated = applyCartResponse(response)
      setNotice('Item removed from cart.')
      return updated
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to remove item.'
      setError(message)
      return null
    } finally {
      setMutating(false)
    }
  }

  async function clearCustomerCart() {
    setMutating(true)
    setError('')
    setNotice('')
    try {
      const response = await clearCartApi({
        pinCode: activePin || null,
        addressId: activeAddressId,
      })
      const updated = applyCartResponse(response)
      knownPricesRef.current = {}
      setSuggestions([])
      setLocationAlternatives([])
      setNotice('Your shopping cart has been cleared.')
      return updated
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to clear cart.'
      setError(message)
      return null
    } finally {
      setMutating(false)
    }
  }

  async function replaceUnavailableItem(cartItemId, replacementFoodItemId, replacementName) {
    if (!activePin) {
      setError('Select a 6-digit delivery PIN code before replacing unavailable items.')
      openSelector()
      return null
    }

    setMutating(true)
    setError('')
    setNotice('')
    try {
      const response = await replaceCartItem(cartItemId, replacementFoodItemId, {
        deliveryPinCode: activePin,
        deliveryAddressId: activeAddressId,
      })
      const updated = applyCartResponse(response)
      if (!updated.empty && !updated.checkoutReady) {
        await loadSuggestions()
      } else {
        setSuggestions([])
      }
      setNotice(
        replacementName
          ? `Replaced unavailable item with ${replacementName}.`
          : 'Unavailable item replaced.'
      )
      return updated
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to replace unavailable item.'
      setError(message)
      return null
    } finally {
      setMutating(false)
    }
  }

  function clearFeedback() {
    setError('')
    setNotice('')
  }

  return (
    <CartContext.Provider
      value={{
        cart,
        loading,
        mutating,
        error,
        notice,
        conflict,
        suggestions,
        locationAlternatives,
        cartCount: cart?.itemCount || 0,
        refreshCart,
        validateCartWithGuardian,
        loadSuggestions,
        addItem,
        confirmRestaurantSwitch,
        cancelRestaurantSwitch,
        updateQuantity,
        removeItem,
        replaceUnavailableItem,
        clearCustomerCart,
        clearFeedback,
      }}
    >
      {children}
    </CartContext.Provider>
  )
}
