import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import AlertMessage from '../../components/common/AlertMessage'
import Button from '../../components/common/Button'
import LoadingSpinner from '../../components/common/LoadingSpinner'

import {
  getAdminUsers,
  updateUserAccountStatus,
} from '../../api/restaurantApi'
import { clearCsrfToken } from '../../api/csrfService'
import useAuth from '../../hooks/useAuth'

function AdminUsersPage() {
  const { user: currentAdmin } = useAuth()

  const [users, setUsers] = useState([])
  const [loading, setLoading] = useState(true)
  const [updatingId, setUpdatingId] = useState(null)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [refreshCount, setRefreshCount] = useState(0)

  useEffect(() => {
    let active = true

    async function loadUsers() {
      setLoading(true)
      setError('')

      try {
        const response = await getAdminUsers()

        if (!response?.success || !Array.isArray(response.data)) {
          throw new Error('Invalid user response.')
        }

        if (active) {
          setUsers(response.data)
        }
      } catch (err) {
        if (active) {
          setUsers([])
          setError(
            err.response?.data?.message ||
              err.message ||
              'Unable to load users.'
          )
        }
      } finally {
        if (active) {
          setLoading(false)
        }
      }
    }

    loadUsers()

    return () => {
      active = false
    }
  }, [refreshCount])

  async function handleToggleUserStatus(targetUser) {
    if (updatingId !== null) return

    setUpdatingId(targetUser.id)
    setError('')
    setSuccess('')

    try {
      const nextActive = !targetUser.active
      const response = await updateUserAccountStatus(targetUser.id, nextActive)

      if (!response?.success) {
        throw new Error('Unable to update account status.')
      }

      setSuccess(
        `${targetUser.fullName} is now ${nextActive ? 'active' : 'suspended'}.`
      )
      setRefreshCount((c) => c + 1)
    } catch (err) {
      if (err.response?.status === 403) {
        clearCsrfToken()
        setError('Security token expired or access denied.')
      } else {
        setError(
          err.response?.data?.message ||
            err.message ||
            'Unable to update account status.'
        )
      }
    } finally {
      setUpdatingId(null)
    }
  }

  if (loading) {
    return (
      <LoadingSpinner
        message="Loading user accounts..."
        fullPage
      />
    )
  }

  return (
    <main className="qb-page qb-section">
      <div className="container">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
          <div>
            <p className="qb-text-primary fw-bold mb-1">
              QUICKBITE ADMIN
            </p>
            <h1 className="h2 mb-1">User Account Governance</h1>
            <p className="qb-text-muted mb-0">
              Review registered customers, restaurant owners, and account status.
            </p>
          </div>

          <div className="d-flex flex-wrap gap-2">
            <Link to="/admin" className="qb-btn qb-btn-outline">
              Back to Dashboard
            </Link>
            <Link to="/admin/restaurants" className="qb-btn qb-btn-primary">
              Manage Restaurants
            </Link>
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

        <div className="qb-card table-responsive">
          <table className="table align-middle mb-0">
            <thead>
              <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Email</th>
                <th>Phone</th>
                <th>Role</th>
                <th>Status</th>
                <th className="text-end">Action</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => {
                const isSelf = currentAdmin?.id === u.id
                return (
                  <tr key={u.id}>
                    <td>{u.id}</td>
                    <td className="fw-semibold">{u.fullName}</td>
                    <td>{u.email}</td>
                    <td>{u.phone}</td>
                    <td>
                      <span className="badge text-bg-light border text-dark">
                        {u.role}
                      </span>
                    </td>
                    <td>
                      <span
                        className={`badge rounded-pill ${
                          u.active ? 'text-bg-success' : 'text-bg-danger'
                        }`}
                      >
                        {u.active ? 'Active' : 'Suspended'}
                      </span>
                    </td>
                    <td className="text-end">
                      <Button
                        variant={u.active ? 'outline' : 'primary'}
                        disabled={isSelf || updatingId !== null}
                        loading={updatingId === u.id}
                        onClick={() => handleToggleUserStatus(u)}
                      >
                        {isSelf
                          ? 'Current Admin'
                          : u.active
                            ? 'Suspend'
                            : 'Reactivate'}
                      </Button>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      </div>
    </main>
  )
}

export default AdminUsersPage
