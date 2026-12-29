import { Link } from 'react-router-dom'
import { ArrowRight, MapPin, Star } from 'lucide-react'

import foodSpread from '../../assets/restaurants/food-spread.jpg'

const restaurantFallbackPhotos = [
  '/images/food/veg-thali.jpg',
  '/images/food/paneer-butter-masala.jpg',
  '/images/food/chicken-biryani.jpg',
]

function normalizeText(value) {
  return String(value || '').trim().toLowerCase()
}

export function getRestaurantImage(restaurant) {
  const name = normalizeText(restaurant?.name)
  const description = normalizeText(restaurant?.description)
  const cuisine = normalizeText(restaurant?.cuisineType)
  const combined = `${name} ${description} ${cuisine}`

  if (combined.includes('deccan darbar')) {
    return '/images/food/veg-thali.jpg'
  }
  if (combined.includes('nashta') || combined.includes('breakfast') || combined.includes('poha')) {
    return '/images/food/kanda-poha.jpg'
  }
  if (combined.includes('biryani')) {
    return '/images/food/chicken-biryani.jpg'
  }
  if (combined.includes('pizza') || combined.includes('pizzeria') || cuisine.includes('italian')) {
    return '/images/food/margherita-pizza.jpg'
  }
  if (combined.includes('coastal') || cuisine.includes('south indian')) {
    return '/images/food/masala-dosa.jpg'
  }
  if (combined.includes('spice') || cuisine.includes('indian')) {
    return '/images/food/paneer-butter-masala.jpg'
  }

  const restaurantId = Number(restaurant?.id) || 0
  return restaurantFallbackPhotos[Math.abs(restaurantId) % restaurantFallbackPhotos.length]
}

function RestaurantCard({ restaurant }) {
  if (!restaurant) {
    return null
  }

  const imageSrc = getRestaurantImage(restaurant)

  const {
    id,
    name,
    description,
    cuisineType,
    city,
    address,
    open,
    busyMode,
    rating,
  } = restaurant

  const numericRating = Number(rating)
  const hasRating =
    rating !== null &&
    rating !== undefined &&
    Number.isFinite(numericRating) &&
    numericRating > 0

  const ratingLabel = hasRating ? numericRating.toFixed(1) : 'New'
  const isOpen = open === true

  function handleImageError(event) {
    const image = event.currentTarget
    if (image.getAttribute('src') !== foodSpread) {
      image.src = foodSpread
    }
  }

  return (
    <article className="qb-restaurant-card h-100">
      <div className="qb-restaurant-card__media">
        <img
          src={imageSrc}
          alt={`${name} signature cuisine`}
          className="qb-restaurant-card__image"
          loading="lazy"
          decoding="async"
          onError={handleImageError}
        />

        <span
          className={`qb-restaurant-card__status ${
            isOpen
              ? 'qb-restaurant-card__status--open'
              : 'qb-restaurant-card__status--closed'
          }`}
        >
          <span
            className="qb-restaurant-card__status-dot"
            aria-hidden="true"
          />
          {isOpen ? 'Open' : 'Closed'}
        </span>
        {busyMode === true && (
          <span className="badge text-bg-warning position-absolute top-0 start-0 m-2">
            Busy — acceptance may be delayed
          </span>
        )}
      </div>

      <div className="qb-restaurant-card__body">
        <div className="d-flex align-items-start justify-content-between gap-2">
          <div className="flex-grow-1">
            <h3 className="qb-restaurant-card__title">
              {name || 'Restaurant'}
            </h3>

            <p className="qb-restaurant-card__cuisine">
              {cuisineType || 'Multi-cuisine'}
            </p>
          </div>

          <div
            className="qb-restaurant-card__rating"
            aria-label={
              hasRating
                ? `Rating ${ratingLabel} out of 5`
                : 'Not yet rated'
            }
          >
            {hasRating && <Star size={14} fill="currentColor" aria-hidden="true" />}
            <span>{ratingLabel}</span>
          </div>
        </div>

        <p className="qb-restaurant-card__location d-flex align-items-center gap-1">
          <MapPin size={14} className="qb-text-primary flex-shrink-0" aria-hidden="true" />
          <span>
            {city || 'Location unavailable'}
            {' · '}
            {Number(restaurant.deliveryFee) > 0
              ? `₹${Number(restaurant.deliveryFee).toFixed(0)} delivery`
              : 'Free delivery'}
          </span>
        </p>

        <p className="qb-restaurant-card__description">
          {description?.trim() ||
            'Discover delicious food and explore this restaurant.'}
        </p>

        {address && (
          <p className="qb-restaurant-card__address">
            {address}
          </p>
        )}

        <div className="qb-restaurant-card__footer">
          <Link
            to={`/restaurants/${id}`}
            className="qb-restaurant-card__link gap-2"
            aria-label={`View menu for ${name}`}
          >
            <span>View Menu</span>
            <ArrowRight size={16} aria-hidden="true" />
          </Link>
        </div>
      </div>
    </article>
  )
}

export default RestaurantCard
