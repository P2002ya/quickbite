import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import { getActiveCategories } from '../../api/categoryApi'
import {
  createAdminFoodItem,
  getAdminRestaurantMenu,
  updateAdminFoodItem,
  updateAdminFoodItemAvailability,
} from '../../api/foodItemApi'
import {
  addAdminServiceArea,
  getAdminRestaurantById,
  getAdminServiceAreas,
  updateAdminServiceAreaStatus,
} from '../../api/restaurantApi'
import { clearCsrfToken } from '../../api/csrfService'

const emptyDish = {
  categoryId: '',
  name: '',
  description: '',
  price: '',
  vegetarian: true,
  available: true,
  imageUrl: '',
}

function AdminRestaurantMenuPage() {
  const { id } = useParams()

  const [restaurant, setRestaurant] = useState(null)
  const [categories, setCategories] = useState([])
  const [menuItems, setMenuItems] = useState([])
  const [serviceAreas, setServiceAreas] = useState([])
  const [dishForm, setDishForm] = useState(emptyDish)
  const [editingDishId, setEditingDishId] = useState(null)
  const [pinForm, setPinForm] = useState({ pinCode: '', areaName: '' })
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  useEffect(() => {
    let active = true
    const restId = Number(id)

    async function loadAll() {
      setLoading(true)
      setError('')
      try {
        const [rRes, cRes, mRes, aRes] = await Promise.all([
          getAdminRestaurantById(restId),
          getActiveCategories(),
          getAdminRestaurantMenu(restId),
          getAdminServiceAreas(restId),
        ])
        if (active) {
          setRestaurant(rRes.data)
          setCategories(cRes.data || [])
          setMenuItems(mRes.data || [])
          setServiceAreas(aRes.data || [])
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              err.message ||
              'Unable to load restaurant menu.'
          )
        }
      } finally {
        if (active) setLoading(false)
      }
    }

    loadAll()
    return () => {
      active = false
    }
  }, [id, refreshCount])

  async function handleDishSubmit(event) {
    event.preventDefault()
    if (submitting) return

    const payload = {
      categoryId: Number(dishForm.categoryId),
      name: dishForm.name.trim(),
      description: dishForm.description.trim(),
      price: Number(dishForm.price),
      vegetarian: Boolean(dishForm.vegetarian),
      available: Boolean(dishForm.available),
      imageUrl: dishForm.imageUrl.trim() || null,
    }

    if (!payload.categoryId || !payload.name || !Number.isFinite(payload.price) || payload.price < 0) {
      setError('Select a category, enter a dish name, and provide a valid price.')
      return
    }

    setSubmitting(true)
    setError('')
    setSuccess('')

    try {
      const res = editingDishId
        ? await updateAdminFoodItem(editingDishId, payload)
        : await createAdminFoodItem(restaurant.id, payload)

      if (!res?.success) throw new Error('Unable to save dish.')

      setSuccess(editingDishId ? 'Dish updated.' : 'Dish added to menu.')
      setDishForm(emptyDish)
      setEditingDishId(null)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      if (err.response?.status === 403) clearCsrfToken()
      setError(err.response?.data?.message || err.message || 'Unable to save dish.')
    } finally {
      setSubmitting(false)
    }
  }

  async function handleToggleAvailability(item) {
    try {
      await updateAdminFoodItemAvailability(item.id, !item.available)
      setSuccess(`${item.name} marked ${!item.available ? 'Available' : 'Unavailable'}.`)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to update availability.')
    }
  }

  async function handleAddPin(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    try {
      await addAdminServiceArea(restaurant.id, {
        pinCode: pinForm.pinCode.trim(),
        areaName: pinForm.areaName.trim(),
      })
      setPinForm({ pinCode: '', areaName: '' })
      setSuccess('Delivery PIN code added.')
      setRefreshCount((c) => c + 1)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to add PIN code.')
    }
  }

  async function handleTogglePin(area) {
    try {
      await updateAdminServiceAreaStatus(area.id, !area.active)
      setSuccess(`PIN ${area.pinCode} updated.`)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to update PIN code.')
    }
  }

  if (loading) {
    return <LoadingSpinner message="Loading restaurant menu & PINs..." fullPage />
  }

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <Link to="/admin/restaurants" className="d-inline-block fw-semibold mb-2">
              ← Back to Manage Restaurants
            </Link>
            <h1 className="h2 mb-1">{restaurant?.name} — Menu &amp; Service Areas</h1>
            <p className="qb-text-muted mb-0">
              Admin management for dishes and delivery PIN codes.
            </p>
          </div>
          <Link to="/admin/categories" className="qb-btn qb-btn-outline">
            Manage Categories
          </Link>
        </div>

        <AlertMessage type="success" message={success} onClose={() => setSuccess('')} />
        <AlertMessage type="error" message={error} onClose={() => setError('')} />

        <div className="row g-4 mb-4">
          <div className="col-12 col-lg-5">
            <form onSubmit={handleDishSubmit} className="qb-card">
              <h2 className="h5 mb-3">{editingDishId ? 'Edit Dish' : 'Add Dish'}</h2>

              <div className="mb-3">
                <label htmlFor="admDishCat" className="qb-label">Category *</label>
                <select
                  id="admDishCat"
                  className="qb-input"
                  value={dishForm.categoryId}
                  required
                  onChange={(e) => setDishForm((p) => ({ ...p, categoryId: e.target.value }))}
                >
                  <option value="">Select category</option>
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
              </div>

              <div className="mb-3">
                <label htmlFor="admDishName" className="qb-label">Dish Name *</label>
                <input
                  id="admDishName"
                  type="text"
                  className="qb-input"
                  value={dishForm.name}
                  maxLength={150}
                  required
                  onChange={(e) => setDishForm((p) => ({ ...p, name: e.target.value }))}
                />
              </div>

              <div className="row g-2 mb-3">
                <div className="col-6">
                  <label htmlFor="admDishPrice" className="qb-label">Price (₹) *</label>
                  <input
                    id="admDishPrice"
                    type="number"
                    min="0"
                    step="0.01"
                    className="qb-input"
                    value={dishForm.price}
                    required
                    onChange={(e) => setDishForm((p) => ({ ...p, price: e.target.value }))}
                  />
                </div>
                <div className="col-6">
                  <label htmlFor="admDishDiet" className="qb-label">Diet *</label>
                  <select
                    id="admDishDiet"
                    className="qb-input"
                    value={String(dishForm.vegetarian)}
                    onChange={(e) =>
                      setDishForm((p) => ({ ...p, vegetarian: e.target.value === 'true' }))
                    }
                  >
                    <option value="true">Vegetarian</option>
                    <option value="false">Non-Vegetarian</option>
                  </select>
                </div>
              </div>

              <div className="mb-3">
                <label htmlFor="admDishDesc" className="qb-label">Description</label>
                <textarea
                  id="admDishDesc"
                  rows={2}
                  className="qb-input"
                  value={dishForm.description}
                  maxLength={1000}
                  onChange={(e) => setDishForm((p) => ({ ...p, description: e.target.value }))}
                />
              </div>

              <div className="d-flex gap-2">
                <Button type="submit" loading={submitting}>
                  {editingDishId ? 'Save Dish' : 'Add Dish'}
                </Button>
                {editingDishId && (
                  <Button
                    variant="outline"
                    onClick={() => {
                      setEditingDishId(null)
                      setDishForm(emptyDish)
                    }}
                  >
                    Cancel
                  </Button>
                )}
              </div>
            </form>
          </div>

          <div className="col-12 col-lg-7">
            <div className="qb-card mb-4">
              <h2 className="h5 mb-3">Menu Items ({menuItems.length})</h2>
              {menuItems.length === 0 ? (
                <p className="qb-text-muted mb-0">No dishes yet.</p>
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
                                item.available ? 'text-bg-success' : 'text-bg-secondary'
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
                                onClick={() => handleToggleAvailability(item)}
                              >
                                {item.available ? 'Mark Out' : 'Mark In'}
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

            <div className="qb-card">
              <h2 className="h5 mb-3">Delivery PIN Codes</h2>
              <form onSubmit={handleAddPin} className="row g-2 mb-3">
                <div className="col-4">
                  <input
                    type="text"
                    maxLength={6}
                    inputMode="numeric"
                    className="qb-input"
                    placeholder="PIN (411001)"
                    value={pinForm.pinCode}
                    required
                    onChange={(e) => setPinForm((p) => ({ ...p, pinCode: e.target.value }))}
                  />
                </div>
                <div className="col-5">
                  <input
                    type="text"
                    maxLength={100}
                    className="qb-input"
                    placeholder="Area name (optional)"
                    value={pinForm.areaName}
                    onChange={(e) => setPinForm((p) => ({ ...p, areaName: e.target.value }))}
                  />
                </div>
                <div className="col-3">
                  <Button type="submit" fullWidth>Add PIN</Button>
                </div>
              </form>

              <div className="d-flex flex-wrap gap-2">
                {serviceAreas.map((area) => (
                  <button
                    key={area.id}
                    type="button"
                    className={`btn btn-sm ${
                      area.active ? 'btn-outline-success' : 'btn-outline-secondary'
                    }`}
                    onClick={() => handleTogglePin(area)}
                    title="Click to toggle active status"
                  >
                    {area.pinCode}
                    {area.areaName ? ` (${area.areaName})` : ''}
                    {area.active ? ' ✓' : ' (Off)'}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>
    </main>
  )
}

export default AdminRestaurantMenuPage
