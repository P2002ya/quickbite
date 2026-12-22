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
  removeCartItem,
  replaceCartItem,
  updateCartItemQuantity,
  validateCart,
} from '../api/cartApi'
import { clearCsrfToken } from '../api/csrfService'
import useAuth from '../hooks/useAuth'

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
  warnings: [],
  items: [],
}

export function CartProvider({ children }) {
  const { isAuthenticated, isCustomer, loading: authLoading } = useAuth()

  const [cart, setCart] = useState(emptyCartState)
  const [loading, setLoading] = useState(false)
  const [mutating, setMutating] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [conflict, setConflict] = useState(null)
  const [suggestions, setSuggestions] = useState([])

  const knownPricesRef = useRef({})
  const resumingPendingRef = useRef(false)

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
      if (Array.isArray(response.data.items)) {
        recordKnownPrices(response.data.items)
      }
      if (response.data.empty || response.data.checkoutReady) {
        setSuggestions([])
      }
      return response.data
    },
    [recordKnownPrices]
  )

  const refreshCart = useCallback(async () => {
    if (!isAuthenticated || !isCustomer) {
      setCart(emptyCartState)
      return emptyCartState
    }

    setLoading(true)
    setError('')
    try {
      const response = await getCart()
      return applyCartResponse(response)
    } catch (err) {
      const message =
        err.response?.data?.message || err.message || 'Unable to load shopping cart.'
      setError(message)
      return null
    } finally {
      setLoading(false)
    }
  }, [applyCartResponse, isAuthenticated, isCustomer])

  const loadSuggestions = useCallback(async () => {
    if (!isAuthenticated || !isCustomer) {
      setSuggestions([])
      return []
    }
    try {
      const response = await getCartSuggestions()
      if (response?.success && Array.isArray(response.data)) {
        setSuggestions(response.data)
        return response.data
      }
    } catch {
      // Non-fatal; Cart Guardian warnings still guide customer
    }
    setSuggestions([])
    return []
  }, [isAuthenticated, isCustomer])

  const validateCartWithGuardian = useCallback(async () => {
    if (!isAuthenticated || !isCustomer) {
      setCart(emptyCartState)
      setSuggestions([])
      return emptyCartState
    }

    setLoading(true)
    setError('')
    try {
      const response = await validateCart(knownPricesRef.current)
      const evaluated = applyCartResponse(response)
      if (!evaluated.empty && !evaluated.checkoutReady) {
        await loadSuggestions()
      } else {
        setSuggestions([])
      }
      return evaluated
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      const message =
        err.response?.data?.message || err.message || 'Unable to validate shopping cart.'
      setError(message)
      return null
    } finally {
      setLoading(false)
    }
  }, [applyCartResponse, isAuthenticated, isCustomer, loadSuggestions])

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
        })

        const updated = applyCartResponse(response)
        setConflict(null)
        setNotice(`${item.name || 'Item'} added to your cart.`)
        return { status: 'ADDED', cart: updated }
      } catch (err) {
        if (err.response?.status === 409 && err.response?.data?.data?.requestedRestaurantId) {
          setConflict({
            item,
            quantity,
            details: err.response.data.data,
            message: err.response.data.message,
          })
          return { status: 'CONFLICT', details: err.response.data.data }
        }

        if (err.response?.status === 403) {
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
    [applyCartResponse, isAuthenticated, isCustomer, rememberDisplayedDish]
  )

  useEffect(() => {
    if (authLoading) return

    if (isAuthenticated && isCustomer) {
      refreshCart().then(async () => {
        if (resumingPendingRef.current) return
        const pending = readPendingCartIntent()
        if (!pending) return
        // Remove immediately before async write to prevent duplicate additions
        clearPendingCartIntent()
        resumingPendingRef.current = true
        try {
          await addItem(pending, pending.quantity || 1)
        } finally {
          resumingPendingRef.current = false
        }
      })
    } else {
      if (isAuthenticated && !isCustomer) {
        clearPendingCartIntent()
      }
      knownPricesRef.current = {}
      setCart(emptyCartState)
      setConflict(null)
      setError('')
      setNotice('')
    }
  }, [authLoading, isAuthenticated, isCustomer, refreshCart, addItem])

  useEffect(() => {
    if (!notice && !error) return undefined
    const timer = setTimeout(() => {
      setNotice('')
      setError('')
    }, 4500)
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
    setMutating(true)
    setError('')
    setNotice('')
    try {
      const response = await updateCartItemQuantity(cartItemId, quantity)
      const updated = applyCartResponse(response)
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
      const response = await removeCartItem(cartItemId)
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
      const response = await clearCartApi()
      const updated = applyCartResponse(response)
      knownPricesRef.current = {}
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
    setMutating(true)
    setError('')
    setNotice('')
    try {
      const response = await replaceCartItem(cartItemId, replacementFoodItemId)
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
