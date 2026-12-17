import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import {
  createCategory,
  getAdminCategories,
  updateCategory,
  updateCategoryStatus,
} from '../../api/categoryApi'
import { clearCsrfToken } from '../../api/csrfService'

const emptyCategory = { name: '', description: '' }

function AdminCategoryPage() {
  const [categories, setCategories] = useState([])
  const [formData, setFormData] = useState(emptyCategory)
  const [editingId, setEditingId] = useState(null)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [updatingId, setUpdatingId] = useState(null)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  useEffect(() => {
    let active = true

    async function loadCategories() {
      setLoading(true)
      setError('')
      try {
        const res = await getAdminCategories()
        if (!res?.success || !Array.isArray(res.data)) {
          throw new Error('Unable to load categories.')
        }
        if (active) setCategories(res.data)
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message || err.message || 'Unable to load categories.'
          )
        }
      } finally {
        if (active) setLoading(false)
      }
    }

    loadCategories()
    return () => {
      active = false
    }
  }, [refreshCount])

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting) return

    const payload = {
      name: formData.name.trim(),
      description: formData.description.trim(),
    }

    if (!payload.name) {
      setError('Category name is required.')
      return
    }

    setSubmitting(true)
    setError('')
    setSuccess('')

    try {
      const res = editingId
        ? await updateCategory(editingId, payload)
        : await createCategory(payload)

      if (!res?.success) {
        throw new Error('Unable to save category.')
      }

      setSuccess(
        editingId
          ? 'Category updated successfully.'
          : 'Category created successfully.'
      )
      setFormData(emptyCategory)
      setEditingId(null)
      setRefreshCount((c) => c + 1)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      setError(
        err.response?.data?.message || err.message || 'Unable to save category.'
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleToggleStatus(category) {
    if (updatingId !== null) return
    setUpdatingId(category.id)
    setError('')
    setSuccess('')

    try {
      const nextActive = !category.active
      const res = await updateCategoryStatus(category.id, nextActive)
      if (!res?.success) {
        throw new Error('Unable to update category status.')
      }
      setSuccess(
        `${category.name} is now ${nextActive ? 'active' : 'inactive'}.`
      )
      setRefreshCount((c) => c + 1)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
      }
      setError(
        err.response?.data?.message ||
          err.message ||
          'Unable to update category status.'
      )
    } finally {
      setUpdatingId(null)
    }
  }

  if (loading) {
    return <LoadingSpinner message="Loading global categories..." fullPage />
  }

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">QUICKBITE ADMIN</p>
            <h1 className="h2 mb-1">Global Food Categories</h1>
            <p className="qb-text-muted mb-0">
              Create and manage categories shared across all QuickBite restaurants.
            </p>
          </div>

          <div className="d-flex gap-2">
            <Link to="/admin" className="qb-btn qb-btn-outline">
              Back to Dashboard
            </Link>
            <Link to="/admin/restaurants" className="qb-btn qb-btn-outline">
              Manage Restaurants
            </Link>
          </div>
        </div>

        <AlertMessage type="success" message={success} onClose={() => setSuccess('')} />
        <AlertMessage type="error" message={error} onClose={() => setError('')} />

        <div className="row g-4">
          <div className="col-12 col-lg-4">
            <form onSubmit={handleSubmit} className="qb-card">
              <h2 className="h5 mb-3">
                {editingId ? 'Edit Category' : 'Add Category'}
              </h2>

              <div className="mb-3">
                <label htmlFor="catName" className="qb-label">
                  Category Name *
                </label>
                <input
                  id="catName"
                  type="text"
                  className="qb-input"
                  value={formData.name}
                  maxLength={100}
                  required
                  disabled={submitting}
                  placeholder="e.g. Biryani, South Indian, Desserts"
                  onChange={(e) =>
                    setFormData((prev) => ({ ...prev, name: e.target.value }))
                  }
                />
              </div>

              <div className="mb-3">
                <label htmlFor="catDesc" className="qb-label">
                  Description
                </label>
                <textarea
                  id="catDesc"
                  rows={3}
                  className="qb-input"
                  value={formData.description}
                  maxLength={255}
                  disabled={submitting}
                  placeholder="Optional short description"
                  onChange={(e) =>
                    setFormData((prev) => ({
                      ...prev,
                      description: e.target.value,
                    }))
                  }
                />
              </div>

              <div className="d-flex gap-2">
                <Button type="submit" loading={submitting}>
                  {editingId ? 'Update Category' : 'Create Category'}
                </Button>

                {editingId && (
                  <Button
                    variant="outline"
                    onClick={() => {
                      setEditingId(null)
                      setFormData(emptyCategory)
                    }}
                  >
                    Cancel
                  </Button>
                )}
              </div>
            </form>
          </div>

          <div className="col-12 col-lg-8">
            <div className="qb-card table-responsive">
              <table className="table align-middle mb-0">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Category</th>
                    <th>Description</th>
                    <th>Status</th>
                    <th className="text-end">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {categories.length === 0 ? (
                    <tr>
                      <td colSpan={5} className="text-center qb-text-muted py-4">
                        No categories created yet.
                      </td>
                    </tr>
                  ) : (
                    categories.map((cat) => (
                      <tr key={cat.id}>
                        <td>{cat.id}</td>
                        <td className="fw-semibold">{cat.name}</td>
                        <td className="small qb-text-muted">
                          {cat.description || '—'}
                        </td>
                        <td>
                          <span
                            className={`badge rounded-pill ${
                              cat.active ? 'text-bg-success' : 'text-bg-secondary'
                            }`}
                          >
                            {cat.active ? 'Active' : 'Inactive'}
                          </span>
                        </td>
                        <td className="text-end">
                          <div className="d-inline-flex gap-2">
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-primary"
                              onClick={() => {
                                setEditingId(cat.id)
                                setFormData({
                                  name: cat.name,
                                  description: cat.description || '',
                                })
                                setError('')
                                setSuccess('')
                              }}
                            >
                              Edit
                            </button>

                            <button
                              type="button"
                              className={`btn btn-sm ${
                                cat.active
                                  ? 'btn-outline-secondary'
                                  : 'btn-outline-success'
                              }`}
                              disabled={updatingId !== null}
                              onClick={() => handleToggleStatus(cat)}
                            >
                              {cat.active ? 'Deactivate' : 'Activate'}
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </main>
  )
}

export default AdminCategoryPage
