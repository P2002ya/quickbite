import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import { getActiveCategories } from '../../api/categoryApi'
import {
  createOwnerFoodItem,
  deleteOwnerFoodItem,
  getOwnerMenu,
  updateOwnerFoodItem,
  updateOwnerFoodItemAvailability,
} from '../../api/foodItemApi'
import {
  addOwnerServiceArea,
  deleteOwnerServiceArea,
  getOwnerRestaurant,
  getOwnerServiceAreas,
  onboardOwnerRestaurant,
  updateOwnerRestaurant,
  updateOwnerRestaurantStatus,
  updateOwnerServiceAreaStatus,
} from '../../api/restaurantApi'
import { clearCsrfToken } from '../../api/csrfService'
import useAuth from '../../hooks/useAuth'
import KitchenCommandCenter from './KitchenCommandCenter'

const emptyForm = {
  name: '',
  description: '',
  cuisineType: '',
  address: '',
  city: '',
  pinCode: '',
  phone: '',
  deliveryFee: '0.00',
}

const emptyDishForm = {
  categoryId: '',
  name: '',
  description: '',
  price: '',
  vegetarian: true,
  available: true,
  imageUrl: '',
}

const phonePattern = /^[+0-9()\- ]{7,20}$/
const pinPattern = /^[1-9][0-9]{5}$/

function getApprovalBadge(status) {
  if (status === 'APPROVED') return 'text-bg-success'
  if (status === 'REJECTED') return 'text-bg-danger'
  return 'text-bg-warning'
}

function OwnerDashboardPage() {
  const { user } = useAuth()

  const [activeTab, setActiveTab] = useState('PROFILE')
  const [restaurant, setRestaurant] = useState(null)
  const [hasRestaurant, setHasRestaurant] = useState(false)
  const [formData, setFormData] = useState(emptyForm)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [toggling, setToggling] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  // Menu state
  const [categories, setCategories] = useState([])
  const [menuItems, setMenuItems] = useState([])
  const [dishForm, setDishForm] = useState(emptyDishForm)
  const [editingDishId, setEditingDishId] = useState(null)
  const [dishSubmitting, setDishSubmitting] = useState(false)

  // Service area state
  const [serviceAreas, setServiceAreas] = useState([])
  const [pinForm, setPinForm] = useState({ pinCode: '', areaName: '' })
  const [pinSubmitting, setPinSubmitting] = useState(false)

  useEffect(() => {
    let active = true

    async function loadOwnerData() {
      setLoading(true)
      setError('')

      try {
        const [restRes, catRes] = await Promise.all([
          getOwnerRestaurant(),
          getActiveCategories().catch(() => null),
        ])

        if (!restRes?.success || !restRes?.data) {
          throw new Error('Unable to verify restaurant details.')
        }

        if (active) {
          const data = restRes.data
          setRestaurant(data)
          setHasRestaurant(true)
          setFormData({
            name: data.name ?? '',
            description: data.description ?? '',
            cuisineType: data.cuisineType ?? '',
            address: data.address ?? '',
            city: data.city ?? '',
            pinCode: data.pinCode ?? '',
            phone: data.phone ?? '',
            deliveryFee:
              data.deliveryFee !== null && data.deliveryFee !== undefined
                ? String(data.deliveryFee)
                : '0.00',
          })

          if (catRes?.success && Array.isArray(catRes.data)) {
            setCategories(catRes.data)
          }

          const [menuRes, areaRes] = await Promise.all([
            getOwnerMenu().catch(() => null),
            getOwnerServiceAreas().catch(() => null),
          ])
          if (active && menuRes?.success && Array.isArray(menuRes.data)) {
            setMenuItems(menuRes.data)
          }
          if (active && areaRes?.success && Array.isArray(areaRes.data)) {
            setServiceAreas(areaRes.data)
          }
        }
      } catch (err) {
        if (!active) return

        if (err.response?.status === 404) {
          setRestaurant(null)
          setHasRestaurant(false)
          setFormData(emptyForm)
          setMenuItems([])
          setServiceAreas([])
        } else {
          setError(
            err.response?.data?.message ||
              err.message ||
              'Unable to load your restaurant.'
          )
        }
      } finally {
        if (active) {
          setLoading(false)
        }
      }
    }

    loadOwnerData()

    return () => {
      active = false
    }
  }, [refreshCount])

  function handleChange(event) {
    const { name, value } = event.target

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }))

    setError('')
    setSuccess('')
  }

  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting) return

    const feeValue = Number(formData.deliveryFee)

    const payload = {
      name: formData.name.trim(),
      description: formData.description.trim(),
      cuisineType: formData.cuisineType.trim(),
      address: formData.address.trim(),
      city: formData.city.trim(),
      pinCode: formData.pinCode.trim(),
      phone: formData.phone.trim(),
      deliveryFee: Number.isFinite(feeValue) ? feeValue : -1,
    }

    if (
      !payload.name ||
      !payload.cuisineType ||
      !payload.address ||
      !payload.city ||
      !payload.pinCode ||
      !payload.phone
    ) {
      setError('Please complete all required restaurant fields.')
      return
    }

    if (!pinPattern.test(payload.pinCode)) {
      setError('Enter a valid 6-digit Indian PIN code.')
      return
    }

    if (!phonePattern.test(payload.phone)) {
      setError('Enter a valid restaurant contact number.')
      return
    }

    if (payload.deliveryFee < 0) {
      setError('Delivery fee must be 0.00 or greater.')
      return
    }

    setSubmitting(true)
    setError('')
    setSuccess('')

    try {
      const response = hasRestaurant
        ? await updateOwnerRestaurant(payload)
        : await onboardOwnerRestaurant(payload)

      if (!response?.success || !response?.data) {
        throw new Error('Unable to verify saved restaurant details.')
      }

      setRestaurant(response.data)
      setHasRestaurant(true)
      setSuccess(
        hasRestaurant
          ? 'Restaurant profile updated successfully.'
          : 'Restaurant submitted for administrator approval.'
      )
      setRefreshCount((c) => c + 1)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
        setError('Security token expired or access denied. Please try again.')
      } else {
        setError(
          err.response?.data?.message ||
            err.message ||
            'Unable to save restaurant details.'
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  async function handleToggleOpen() {
    if (!restaurant || toggling) return

    setToggling(true)
    setError('')
    setSuccess('')

    try {
      const response = await updateOwnerRestaurantStatus(!restaurant.open)

      if (!response?.success || !response?.data) {
        throw new Error('Unable to update opening status.')
      }

      setRestaurant(response.data)
      setSuccess(
        `${response.data.name} is now ${
          response.data.open ? 'Open' : 'Closed'
        }.`
      )
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
        setError('Security token expired or access denied. Please try again.')
      } else {
        setError(
          err.response?.data?.message ||
            err.message ||
            'Unable to update restaurant status.'
        )
      }
    } finally {
      setToggling(false)
    }
  }

  async function handleDishSubmit(event) {
    event.preventDefault()
    if (dishSubmitting) return

    const priceVal = Number(dishForm.price)
    const payload = {
      categoryId: Number(dishForm.categoryId),
      name: dishForm.name.trim(),
      description: dishForm.description.trim(),
      price: Number.isFinite(priceVal) ? priceVal : -1,
      vegetarian: Boolean(dishForm.vegetarian),
      available: Boolean(dishForm.available),
      imageUrl: dishForm.imageUrl.trim() || null,
    }

    if (!payload.categoryId || !payload.name || payload.price < 0) {
      setError('Select a category, enter a dish name, and provide a valid price.')
      return
    }

    setDishSubmitting(true)
    setError('')
    setSuccess('')

    try {
      const res = editingDishId
        ? await updateOwnerFoodItem(editingDishId, payload)
        : await createOwnerFoodItem(payload)

      if (!res?.success) throw new Error('Unable to save food item.')

      setSuccess(editingDishId ? 'Menu item updated.' : 'Menu item added.')
      setDishForm(emptyDishForm)
      setEditingDishId(null)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setError(err.response?.data?.message || err.message || 'Unable to save menu item.')
    } finally {
      setDishSubmitting(false)
    }
  }

  async function handleToggleDishAvailability(item) {
    setError('')
    setSuccess('')
    try {
      const res = await updateOwnerFoodItemAvailability(item.id, !item.available)
      if (res?.success) {
        setSuccess(
          `${item.name} marked ${!item.available ? 'Available' : 'Unavailable'}.`
        )
        setRefreshCount((c) => c + 1)
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to update availability.')
    }
  }

  async function handleDeleteDish(item) {
    setError('')
    setSuccess('')
    try {
      await deleteOwnerFoodItem(item.id)
      setSuccess(`${item.name} removed from menu.`)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to remove dish.')
    }
  }

  async function handleAddServiceArea(event) {
    event.preventDefault()
    if (pinSubmitting) return

    const cleanPin = pinForm.pinCode.trim()
    if (!pinPattern.test(cleanPin)) {
      setError('Enter a valid 6-digit Indian PIN code.')
      return
    }

    setPinSubmitting(true)
    setError('')
    setSuccess('')

    try {
      const res = await addOwnerServiceArea({
        pinCode: cleanPin,
        areaName: pinForm.areaName.trim(),
      })
      if (res?.success) {
        setPinForm({ pinCode: '', areaName: '' })
        setSuccess(`Delivery PIN code ${cleanPin} added.`)
        setRefreshCount((c) => c + 1)
      }
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setError(err.response?.data?.message || 'Unable to add PIN code.')
    } finally {
      setPinSubmitting(false)
    }
  }

  async function handleToggleServiceArea(area) {
    setError('')
    setSuccess('')
    try {
      await updateOwnerServiceAreaStatus(area.id, !area.active)
      setSuccess(`PIN ${area.pinCode} ${!area.active ? 'activated' : 'paused'}.`)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to update PIN status.')
    }
  }

  async function handleDeleteServiceArea(area) {
    setError('')
    setSuccess('')
    try {
      await deleteOwnerServiceArea(area.id)
      setSuccess(`PIN ${area.pinCode} removed.`)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to remove PIN.')
    }
  }

  if (loading) {
    return (
      <LoadingSpinner
        message="Loading owner dashboard..."
        fullPage
      />
    )
  }

  const canToggleOpen =
    restaurant &&
    restaurant.active === true &&
    restaurant.approvalStatus === 'APPROVED'

  const isSuspended = restaurant?.active === false

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">
              QUICKBITE PARTNER PORTAL
            </p>
            <h1 className="h2 mb-1">Restaurant Owner Dashboard</h1>
            <p className="qb-text-muted mb-0">
              Welcome, {user?.fullName}. Manage your restaurant, menu items, and delivery PIN codes.
            </p>
          </div>

          <div className="d-flex flex-wrap gap-2">
            <Link to="/restaurants" className="qb-btn qb-btn-outline">
              Browse Marketplace
            </Link>
            {restaurant?.id &&
              restaurant.approvalStatus === 'APPROVED' &&
              restaurant.active === true && (
                <Link
                  to={`/restaurants/${restaurant.id}`}
                  className="qb-btn qb-btn-primary"
                >
                  View Public Page
                </Link>
              )}
          </div>
        </div>

        <AlertMessage
          type="success"
          message={success}
          onClose={() => setSuccess('')}
        />

        <AlertMessage
          type="error"
          message={error}
          onClose={() => setError('')}
        />

        {hasRestaurant && restaurant && (
          <section className="qb-card mb-4">
            <div className="d-flex flex-wrap justify-content-between align-items-start gap-3">
              <div>
                <div className="d-flex flex-wrap align-items-center gap-2 mb-2">
                  <h2 className="h4 mb-0">{restaurant.name}</h2>

                  <span
                    className={`badge rounded-pill ${getApprovalBadge(
                      restaurant.approvalStatus
                    )}`}
                  >
                    {restaurant.approvalStatus}
                  </span>

                  <span
                    className={`badge rounded-pill ${
                      restaurant.active ? 'text-bg-success' : 'text-bg-danger'
                    }`}
                  >
                    {restaurant.active ? 'Active' : 'Suspended'}
                  </span>

                  <span
                    className={`badge rounded-pill ${
                      restaurant.open ? 'text-bg-success' : 'text-bg-secondary'
                    }`}
                  >
                    {restaurant.open ? 'Open' : 'Closed'}
                  </span>
                </div>

                <p className="qb-text-muted mb-1">
                  <strong>Cuisine:</strong> {restaurant.cuisineType} ·{' '}
                  <strong>City:</strong> {restaurant.city} ({restaurant.pinCode || 'No PIN'})
                </p>

                <p className="qb-text-muted mb-0">
                  <strong>Delivery Fee:</strong>{' '}
                  {Number(restaurant.deliveryFee) > 0
                    ? `₹${Number(restaurant.deliveryFee).toFixed(2)}`
                    : 'Free Delivery'}
                  {' · '}
                  <strong>Menu Dishes:</strong> {menuItems.length}
                  {' · '}
                  <strong>Delivery PINs:</strong> {serviceAreas.length}
                </p>
              </div>

              <div className="d-flex flex-wrap gap-2">
                <Button
                  variant={restaurant.open ? 'outline' : 'primary'}
                  disabled={!canToggleOpen || toggling}
                  loading={toggling}
                  onClick={handleToggleOpen}
                >
                  {restaurant.open ? 'Close Restaurant' : 'Open Restaurant'}
                </Button>

                <Button
                  variant="outline"
                  onClick={() => setRefreshCount((c) => c + 1)}
                >
                  Refresh Status
                </Button>
              </div>
            </div>

            {restaurant.approvalStatus === 'PENDING' && (
              <div className="alert alert-warning mt-3 mb-0" role="status">
                Your restaurant is pending administrator approval. It will appear publicly once approved, and you can already prepare your menu and service areas.
              </div>
            )}

            {restaurant.approvalStatus === 'REJECTED' && (
              <div className="alert alert-danger mt-3 mb-0" role="alert">
                <strong>Onboarding rejected:</strong>{' '}
                {restaurant.rejectionReason || 'Please update your details and resubmit.'}
                <div className="small mt-1">
                  Saving updated restaurant details below will resubmit your application for review.
                </div>
              </div>
            )}

            {isSuspended && (
              <div className="alert alert-danger mt-3 mb-0" role="alert">
                <strong>Restaurant suspended:</strong>{' '}
                {restaurant.suspendedReason || 'Contact QuickBite support for assistance.'}
              </div>
            )}
          </section>
        )}

        {hasRestaurant && (
          <div className="d-flex flex-wrap gap-2 mb-4" role="tablist" aria-label="Owner workspace tabs">
            <button
              type="button"
              className={`btn ${
                activeTab === 'PROFILE' ? 'btn-warning fw-semibold' : 'btn-outline-secondary'
              }`}
              onClick={() => setActiveTab('PROFILE')}
            >
              Restaurant Profile
            </button>
            <button
              type="button"
              className={`btn ${
                activeTab === 'MENU' ? 'btn-warning fw-semibold' : 'btn-outline-secondary'
              }`}
              onClick={() => setActiveTab('MENU')}
            >
              Menu Management ({menuItems.length})
            </button>
            <button
              type="button"
              className={`btn ${
                activeTab === 'AREAS' ? 'btn-warning fw-semibold' : 'btn-outline-secondary'
              }`}
              onClick={() => setActiveTab('AREAS')}
            >
              Delivery PIN Codes ({serviceAreas.length})
            </button>
            <button
              type="button"
              className={`btn ${
                activeTab === 'KITCHEN' ? 'btn-warning fw-semibold' : 'btn-outline-secondary'
              }`}
              onClick={() => setActiveTab('KITCHEN')}
            >
              Kitchen Command Center
            </button>
          </div>
        )}

        {(!hasRestaurant || activeTab === 'PROFILE') && (
          <section className="qb-card">
            <h2 className="h4 mb-2">
              {hasRestaurant ? 'Update Restaurant Profile' : 'Onboard Your Restaurant'}
            </h2>
            <p className="qb-text-muted mb-4">
              {hasRestaurant
                ? 'Keep your restaurant contact, PIN code, and delivery fee up to date.'
                : 'Submit your restaurant details to join QuickBite. New listings require administrator approval.'}
            </p>

            <form onSubmit={handleSubmit} noValidate>
              <div className="row g-3">
                <div className="col-12 col-md-6">
                  <label htmlFor="ownerRestName" className="qb-label">
                    Restaurant Name *
                  </label>
                  <input
                    id="ownerRestName"
                    name="name"
                    type="text"
                    className="qb-input"
                    value={formData.name}
                    onChange={handleChange}
                    maxLength={150}
                    required
                    disabled={submitting || isSuspended}
                    placeholder="e.g. Spice Courtyard"
                  />
                </div>

                <div className="col-12 col-md-6">
                  <label htmlFor="ownerRestCuisine" className="qb-label">
                    Cuisine Type *
                  </label>
                  <input
                    id="ownerRestCuisine"
                    name="cuisineType"
                    type="text"
                    className="qb-input"
                    value={formData.cuisineType}
                    onChange={handleChange}
                    maxLength={100}
                    required
                    disabled={submitting || isSuspended}
                    placeholder="e.g. North Indian, South Indian"
                  />
                </div>

                <div className="col-12">
                  <label htmlFor="ownerRestDescription" className="qb-label">
                    Description
                  </label>
                  <textarea
                    id="ownerRestDescription"
                    name="description"
                    className="qb-input"
                    rows={3}
                    value={formData.description}
                    onChange={handleChange}
                    maxLength={1000}
                    disabled={submitting || isSuspended}
                    placeholder="Tell customers about your kitchen and signature dishes"
                  />
                </div>

                <div className="col-12">
                  <label htmlFor="ownerRestAddress" className="qb-label">
                    Street Address *
                  </label>
                  <input
                    id="ownerRestAddress"
                    name="address"
                    type="text"
                    className="qb-input"
                    value={formData.address}
                    onChange={handleChange}
                    maxLength={500}
                    required
                    disabled={submitting || isSuspended}
                    placeholder="Shop/Plot, Street, Landmark"
                  />
                </div>

                <div className="col-12 col-md-4">
                  <label htmlFor="ownerRestCity" className="qb-label">
                    City *
                  </label>
                  <input
                    id="ownerRestCity"
                    name="city"
                    type="text"
                    className="qb-input"
                    value={formData.city}
                    onChange={handleChange}
                    maxLength={100}
                    required
                    disabled={submitting || isSuspended}
                    placeholder="e.g. Pune"
                  />
                </div>

                <div className="col-12 col-md-4">
                  <label htmlFor="ownerRestPin" className="qb-label">
                    PIN Code *
                  </label>
                  <input
                    id="ownerRestPin"
                    name="pinCode"
                    type="text"
                    inputMode="numeric"
                    className="qb-input"
                    value={formData.pinCode}
                    onChange={handleChange}
                    maxLength={6}
                    required
                    disabled={submitting || isSuspended}
                    placeholder="e.g. 411001"
                  />
                </div>

                <div className="col-12 col-md-4">
                  <label htmlFor="ownerRestPhone" className="qb-label">
                    Contact Number *
                  </label>
                  <input
                    id="ownerRestPhone"
                    name="phone"
                    type="tel"
                    className="qb-input"
                    value={formData.phone}
                    onChange={handleChange}
                    maxLength={20}
                    required
                    disabled={submitting || isSuspended}
                    placeholder="e.g. 9876543210"
                  />
                </div>

                <div className="col-12 col-md-4">
                  <label htmlFor="ownerRestFee" className="qb-label">
                    Delivery Fee (₹) *
                  </label>
                  <input
                    id="ownerRestFee"
                    name="deliveryFee"
                    type="number"
                    step="0.01"
                    min="0"
                    className="qb-input"
                    value={formData.deliveryFee}
                    onChange={handleChange}
                    required
                    disabled={submitting || isSuspended}
                  />
                </div>
              </div>

              <div className="mt-4">
                <Button type="submit" loading={submitting} disabled={isSuspended}>
                  {hasRestaurant ? 'Save Restaurant Profile' : 'Submit for Approval'}
                </Button>
              </div>
            </form>
          </section>
        )}

        {hasRestaurant && activeTab === 'MENU' && (
          <div className="row g-4">
            <div className="col-12 col-lg-5">
              <form onSubmit={handleDishSubmit} className="qb-card">
                <h2 className="h5 mb-3">
                  {editingDishId ? 'Edit Menu Item' : 'Add Menu Item'}
                </h2>

                {categories.length === 0 && (
                  <div className="alert alert-warning small">
                    No active categories found. Ask an administrator to add food categories first.
                  </div>
                )}

                <div className="mb-3">
                  <label htmlFor="ownerDishCat" className="qb-label">Category *</label>
                  <select
                    id="ownerDishCat"
                    className="qb-input"
                    value={dishForm.categoryId}
                    required
                    disabled={dishSubmitting || isSuspended}
                    onChange={(e) =>
                      setDishForm((p) => ({ ...p, categoryId: e.target.value }))
                    }
                  >
                    <option value="">Select category</option>
                    {categories.map((cat) => (
                      <option key={cat.id} value={cat.id}>
                        {cat.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="mb-3">
                  <label htmlFor="ownerDishName" className="qb-label">Dish Name *</label>
                  <input
                    id="ownerDishName"
                    type="text"
                    className="qb-input"
                    value={dishForm.name}
                    maxLength={150}
                    required
                    disabled={dishSubmitting || isSuspended}
                    placeholder="e.g. Paneer Butter Masala"
                    onChange={(e) =>
                      setDishForm((p) => ({ ...p, name: e.target.value }))
                    }
                  />
                </div>

                <div className="row g-2 mb-3">
                  <div className="col-6">
                    <label htmlFor="ownerDishPrice" className="qb-label">Price (₹) *</label>
                    <input
                      id="ownerDishPrice"
                      type="number"
                      min="0"
                      step="0.01"
                      className="qb-input"
                      value={dishForm.price}
                      required
                      disabled={dishSubmitting || isSuspended}
                      placeholder="199.00"
                      onChange={(e) =>
                        setDishForm((p) => ({ ...p, price: e.target.value }))
                      }
                    />
                  </div>
                  <div className="col-6">
                    <label htmlFor="ownerDishDiet" className="qb-label">Diet *</label>
                    <select
                      id="ownerDishDiet"
                      className="qb-input"
                      value={String(dishForm.vegetarian)}
                      disabled={dishSubmitting || isSuspended}
                      onChange={(e) =>
                        setDishForm((p) => ({
                          ...p,
                          vegetarian: e.target.value === 'true',
                        }))
                      }
                    >
                      <option value="true">Vegetarian</option>
                      <option value="false">Non-Vegetarian</option>
                    </select>
                  </div>
                </div>

                <div className="mb-3">
                  <label htmlFor="ownerDishDesc" className="qb-label">Description</label>
                  <textarea
                    id="ownerDishDesc"
                    rows={2}
                    className="qb-input"
                    value={dishForm.description}
                    maxLength={1000}
                    disabled={dishSubmitting || isSuspended}
                    placeholder="Describe ingredients or serving size"
                    onChange={(e) =>
                      setDishForm((p) => ({ ...p, description: e.target.value }))
                    }
                  />
                </div>

                <div className="d-flex gap-2">
                  <Button type="submit" loading={dishSubmitting} disabled={isSuspended}>
                    {editingDishId ? 'Update Dish' : 'Add Dish'}
                  </Button>
                  {editingDishId && (
                    <Button
                      variant="outline"
                      onClick={() => {
                        setEditingDishId(null)
                        setDishForm(emptyDishForm)
                      }}
                    >
                      Cancel
                    </Button>
                  )}
                </div>
              </form>
            </div>

            <div className="col-12 col-lg-7">
              <div className="qb-card">
                <h2 className="h5 mb-3">Your Menu ({menuItems.length})</h2>
                {menuItems.length === 0 ? (
                  <p className="qb-text-muted mb-0">
                    No dishes added yet. Use the form on the left to build your menu.
                  </p>
                ) : (
                  <div className="table-responsive">
                    <table className="table align-middle mb-0">
                      <thead>
                        <tr>
                          <th>Dish</th>
                          <th>Category</th>
                          <th>Price</th>
                          <th>Status</th>
                          <th className="text-end">Actions</th>
                        </tr>
                      </thead>
                      <tbody>
                        {menuItems.map((item) => (
                          <tr key={item.id}>
                            <td>
                              <div className="fw-semibold">{item.name}</div>
                              <span
                                className={`badge ${
                                  item.vegetarian ? 'text-bg-success' : 'text-bg-danger'
                                }`}
                              >
                                {item.vegetarian ? 'Veg' : 'Non-Veg'}
                              </span>
                            </td>
                            <td className="small">{item.categoryName}</td>
                            <td>₹{Number(item.price).toFixed(2)}</td>
                            <td>
                              <span
                                className={`badge ${
                                  item.available
                                    ? 'text-bg-success'
                                    : 'text-bg-secondary'
                                }`}
                              >
                                {item.available ? 'Available' : 'Unavailable'}
                              </span>
                            </td>
                            <td className="text-end">
                              <div className="d-inline-flex gap-1">
                                <button
                                  type="button"
                                  className="btn btn-sm btn-outline-primary"
                                  disabled={isSuspended}
                                  onClick={() => {
                                    setEditingDishId(item.id)
                                    setDishForm({
                                      categoryId: String(item.categoryId),
                                      name: item.name,
                                      description: item.description || '',
                                      price: String(item.price),
                                      vegetarian: Boolean(item.vegetarian),
                                      available: Boolean(item.available),
                                      imageUrl: item.imageUrl || '',
                                    })
                                  }}
                                >
                                  Edit
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-sm btn-outline-secondary"
                                  disabled={isSuspended}
                                  onClick={() => handleToggleDishAvailability(item)}
                                >
                                  {item.available ? 'Mark Out' : 'Mark In'}
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-sm btn-outline-danger"
                                  disabled={isSuspended}
                                  onClick={() => handleDeleteDish(item)}
                                >
                                  Delete
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          </div>
        )}

        {hasRestaurant && activeTab === 'AREAS' && (
          <div className="qb-card">
            <h2 className="h5 mb-2">Delivery Service Areas (PIN Codes)</h2>
            <p className="qb-text-muted small mb-4">
              Add 6-digit Indian PIN codes where your restaurant delivers. Customers can filter by PIN code in Smart Meal Finder and Restaurant Search.
            </p>

            <form onSubmit={handleAddServiceArea} className="row g-2 mb-4">
              <div className="col-12 col-md-3">
                <input
                  type="text"
                  maxLength={6}
                  inputMode="numeric"
                  className="qb-input"
                  placeholder="PIN Code (e.g. 411001)"
                  value={pinForm.pinCode}
                  required
                  disabled={pinSubmitting || isSuspended}
                  onChange={(e) =>
                    setPinForm((p) => ({ ...p, pinCode: e.target.value }))
                  }
                />
              </div>
              <div className="col-12 col-md-5">
                <input
                  type="text"
                  maxLength={100}
                  className="qb-input"
                  placeholder="Locality / Area Name (optional)"
                  value={pinForm.areaName}
                  disabled={pinSubmitting || isSuspended}
                  onChange={(e) =>
                    setPinForm((p) => ({ ...p, areaName: e.target.value }))
                  }
                />
              </div>
              <div className="col-12 col-md-4">
                <Button type="submit" loading={pinSubmitting} disabled={isSuspended}>
                  Add Service PIN
                </Button>
              </div>
            </form>

            {serviceAreas.length === 0 ? (
              <p className="qb-text-muted mb-0">No delivery PIN codes added yet.</p>
            ) : (
              <div className="table-responsive">
                <table className="table align-middle mb-0">
                  <thead>
                    <tr>
                      <th>PIN Code</th>
                      <th>Area Name</th>
                      <th>Status</th>
                      <th className="text-end">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {serviceAreas.map((area) => (
                      <tr key={area.id}>
                        <td className="fw-semibold">{area.pinCode}</td>
                        <td className="small qb-text-muted">
                          {area.areaName || '—'}
                        </td>
                        <td>
                          <span
                            className={`badge ${
                              area.active ? 'text-bg-success' : 'text-bg-secondary'
                            }`}
                          >
                            {area.active ? 'Active' : 'Paused'}
                          </span>
                        </td>
                        <td className="text-end">
                          <div className="d-inline-flex gap-2">
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-secondary"
                              onClick={() => handleToggleServiceArea(area)}
                            >
                              {area.active ? 'Pause' : 'Activate'}
                            </button>
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-danger"
                              onClick={() => handleDeleteServiceArea(area)}
                            >
                              Remove
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

          </div>
        )}

        {hasRestaurant && activeTab === 'KITCHEN' && (
          <KitchenCommandCenter restaurant={restaurant} />
        )}
      </div>
    </main>
  )
}

export default OwnerDashboardPage
