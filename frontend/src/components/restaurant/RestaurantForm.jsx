
import { useState } from 'react'
import { Link } from 'react-router-dom'

// Fields must match the existing Spring Boot RestaurantRequest DTO.
const emptyRestaurant = {
  name: '',
  description: '',
  cuisineType: '',
  address: '',
  city: '',
  phone: '',
}

const phonePattern = /^[+0-9()\- ]{7,20}$/

function RestaurantForm({
  initialValues = emptyRestaurant,
  onSubmit,
  submitting = false,
  submitLabel = 'Save Restaurant',
}) {
  const [formData, setFormData] = useState({
    ...emptyRestaurant,
    ...initialValues,
  })

  const [formError, setFormError] = useState('')

  function handleChange(event) {
    const { name, value } = event.target

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }))

    setFormError('')
  }

  function handleSubmit(event) {
    event.preventDefault()

    if (submitting) return

    const payload = {
      name: formData.name.trim(),
      description: formData.description.trim(),
      cuisineType: formData.cuisineType.trim(),
      address: formData.address.trim(),
      city: formData.city.trim(),
      phone: formData.phone.trim(),
    }

    if (
      !payload.name ||
      !payload.cuisineType ||
      !payload.address ||
      !payload.city ||
      !payload.phone
    ) {
      setFormError(
        'Please complete all required fields.'
      )
      return
    }

    if (!phonePattern.test(payload.phone)) {
      setFormError(
        'Enter a valid contact number (7–20 allowed characters).'
      )
      return
    }

    setFormError('')

    onSubmit(payload)
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="qb-card"
      aria-label="Restaurant details form"
    >

      {formError && (
        <div className="alert alert-danger" role="alert">
          {formError}
        </div>
      )}

      <div className="row g-4">

        {/* Restaurant name */}
        <div className="col-12">
          <label
            htmlFor="restaurantName"
            className="qb-label"
          >
            Restaurant Name *
          </label>

          <input
            id="restaurantName"
            name="name"
            type="text"
            className="qb-input"
            value={formData.name}
            onChange={handleChange}
            maxLength={150}
            required
            disabled={submitting}
            placeholder="e.g. Spice Garden"
          />
        </div>

        {/* Description */}
        <div className="col-12">
          <label
            htmlFor="restaurantDescription"
            className="qb-label"
          >
            Description
          </label>

          <textarea
            id="restaurantDescription"
            name="description"
            className="qb-input"
            rows={4}
            value={formData.description}
            onChange={handleChange}
            maxLength={1000}
            disabled={submitting}
            placeholder="Describe the restaurant..."
          />
        </div>

        {/* Cuisine */}
        <div className="col-12 col-md-6">
          <label
            htmlFor="restaurantCuisine"
            className="qb-label"
          >
            Cuisine Type *
          </label>

          <input
            id="restaurantCuisine"
            name="cuisineType"
            type="text"
            className="qb-input"
            value={formData.cuisineType}
            onChange={handleChange}
            maxLength={100}
            required
            disabled={submitting}
            placeholder="e.g. Indian, Italian"
          />
        </div>

        {/* City */}
        <div className="col-12 col-md-6">
          <label
            htmlFor="restaurantCity"
            className="qb-label"
          >
            City *
          </label>

          <input
            id="restaurantCity"
            name="city"
            type="text"
            className="qb-input"
            value={formData.city}
            onChange={handleChange}
            maxLength={100}
            required
            disabled={submitting}
            placeholder="e.g. Pune"
          />
        </div>

        {/* Address */}
        <div className="col-12">
          <label
            htmlFor="restaurantAddress"
            className="qb-label"
          >
            Address *
          </label>

          <textarea
            id="restaurantAddress"
            name="address"
            className="qb-input"
            rows={3}
            value={formData.address}
            onChange={handleChange}
            maxLength={500}
            required
            disabled={submitting}
            placeholder="Enter the full restaurant address"
          />
        </div>

        {/* Phone */}
        <div className="col-12 col-md-6">
          <label
            htmlFor="restaurantPhone"
            className="qb-label"
          >
            Contact Number *
          </label>

          <input
            id="restaurantPhone"
            name="phone"
            type="tel"
            className="qb-input"
            value={formData.phone}
            onChange={handleChange}
            maxLength={20}
            pattern="[+0-9() -]{7,20}"
            title="Use 7 to 20 characters: numbers, +, spaces, brackets or hyphens."
            required
            disabled={submitting}
            placeholder="e.g. 9876543210"
          />
        </div>

      </div>

      {/* Form actions */}
      <div className="d-flex flex-wrap gap-3 mt-4">

        <button
          type="submit"
          className="qb-btn qb-btn-primary"
          disabled={submitting}
        >
          {submitting ? 'Saving...' : submitLabel}
        </button>

        <Link
          to="/admin/restaurants"
          className="qb-btn qb-btn-outline"
          aria-disabled={submitting}
          onClick={(event) => {
            if (submitting) event.preventDefault()
          }}
        >
          Cancel
        </Link>

      </div>

      <p className="qb-text-muted small mt-3 mb-0">
        * Required fields
      </p>
    </form>
  )
}

export default RestaurantForm
