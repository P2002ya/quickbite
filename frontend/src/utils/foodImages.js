import biryaniPhoto from '../assets/restaurants/biryani.jpg'
import pizzaPhoto from '../assets/restaurants/pizza.jpg'
import foodSpread from '../assets/restaurants/food-spread.jpg'
import fineDining from '../assets/restaurants/fine-dining.jpg'
import restaurantTable from '../assets/restaurants/restaurant-table.jpg'

const fallbackPhotos = [foodSpread, biryaniPhoto, pizzaPhoto, fineDining, restaurantTable]

export function getFoodItemImage(item) {
  const customUrl = String(item?.imageUrl || '').trim()
  if (customUrl && (customUrl.startsWith('http://') || customUrl.startsWith('https://') || customUrl.startsWith('/'))) {
    return customUrl
  }

  const text = `${item?.name || ''} ${item?.categoryName || ''} ${item?.description || ''}`.toLowerCase()

  if (text.includes('biryani') || text.includes('pulao') || text.includes('rice')) {
    return biryaniPhoto
  }

  if (text.includes('pizza') || text.includes('pasta') || text.includes('margherita') || text.includes('italian')) {
    return pizzaPhoto
  }

  if (text.includes('thali') || text.includes('curry') || text.includes('paneer') || text.includes('masala')) {
    return foodSpread
  }

  const index = Math.abs(Number(item?.id) || 0) % fallbackPhotos.length
  return fallbackPhotos[index]
}

export function getFallbackFoodImage() {
  return foodSpread
}
