import { Link } from 'react-router-dom'

import foodSpread from '../../assets/restaurants/food-spread.jpg'
import fineDining from '../../assets/restaurants/fine-dining.jpg'
import restaurantTable from '../../assets/restaurants/restaurant-table.jpg'
import biryaniPhoto from '../../assets/restaurants/biryani.jpg'
import pizzaPhoto from '../../assets/restaurants/pizza.jpg'

// Locally stored illustrative restaurant photos.
// These do not require an internet connection at runtime.
const fallbackPhotos = [
  foodSpread,
  fineDining,
  restaurantTable,
]

function normalizeText(value) {
  return String(value || '').trim().toLowerCase()
}

function getRestaurantImage(restaurant) {
  const name = normalizeText(restaurant?.name)
  const description = normalizeText(restaurant?.description)
  const cuisine = normalizeText(restaurant?.cuisineType)

  const combinedText = `${name} ${description} ${cuisine}`

  if (
    combinedText.includes('biryani') ||
    combinedText.includes('biryani house')
  ) {
    return biryaniPhoto
  }

  if (
    combinedText.includes('pizza') ||
    combinedText.includes('pizzeria') ||
    cuisine.includes('italian')
  ) {
    return pizzaPhoto
  }

  if (combinedText.includes('coastal')) {
    return restaurantTable
  }

  if (combinedText.includes('spice') || cuisine.includes('indian')) {
    return foodSpread
  }

  const restaurantId = Number(restaurant?.id) || 0
  const photoIndex =
    Math.abs(restaurantId) % fallbackPhotos.length

  return fallbackPhotos[photoIndex]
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
    rating,
  } = restaurant

  const numericRating = Number(rating)

  const hasRating =
    rating !== null &&
    rating !== undefined &&
    Number.isFinite(numericRating) &&
    numericRating > 0

  const ratingLabel = hasRating
    ? numericRating.toFixed(1)
    : 'New'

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
          alt={`Illustrative dining photograph for ${name}`}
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
            {hasRating && (
              <span aria-hidden="true">★</span>
            )}
            <span>{ratingLabel}</span>
          </div>
        </div>

        <p className="qb-restaurant-card__location">
          <span aria-hidden="true">📍 </span>
          {city || 'Location unavailable'}
          {' · '}
          {Number(restaurant.deliveryFee) > 0
            ? `₹${Number(restaurant.deliveryFee).toFixed(2)} delivery`
            : 'Free delivery'}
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
            className="qb-restaurant-card__link"
            aria-label={`View details for ${name}`}
          >
            View Restaurant
            <span aria-hidden="true"> →</span>
          </Link>
        </div>
      </div>
    </article>
  )
}

export default RestaurantCard
