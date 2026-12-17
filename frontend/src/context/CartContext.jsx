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
  removeCartItem,
  updateCartItemQuantity,
  validateCart,
} from '../api/cartApi'
import { clearCsrfToken } from '../api/csrfService'
import useAuth from '../hooks/useAuth'

export const CartContext = createContext(null)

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

  const knownPricesRef = useRef({})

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

  const validateCartWithGuardian = useCallback(async () => {
    if (!isAuthenticated || !isCustomer) {
      setCart(emptyCartState)
      return emptyCartState
    }

    setLoading(true)
    setError('')
    try {
      const response = await validateCart(knownPricesRef.current)
      return applyCartResponse(response)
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
  }, [applyCartResponse, isAuthenticated, isCustomer])

  useEffect(() => {
    if (authLoading) return

    if (isAuthenticated && isCustomer) {
      refreshCart()
    } else {
      knownPricesRef.current = {}
      setCart(emptyCartState)
      setConflict(null)
      setError('')
      setNotice('')
    }
  }, [authLoading, isAuthenticated, isCustomer, refreshCart])

  function rememberDisplayedDish(item) {
    if (item?.id && item?.price !== undefined && item?.price !== null) {
      knownPricesRef.current[item.id] = item.price
    }
  }

  async function addItem(item, quantity = 1, options = {}) {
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
      setNotice(`${item.name} added to your cart.`)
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
  }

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
        cartCount: cart?.itemCount || 0,
        refreshCart,
        validateCartWithGuardian,
        addItem,
        confirmRestaurantSwitch,
        cancelRestaurantSwitch,
        updateQuantity,
        removeItem,
        clearCustomerCart,
        clearFeedback,
      }}
    >
      {children}
    </CartContext.Provider>
  )
}
