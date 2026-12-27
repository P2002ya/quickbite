import { useContext } from 'react'
import { LocationContext } from '../context/LocationContext'

function useDeliveryLocation() {
  const context = useContext(LocationContext)
  if (!context) {
    throw new Error('useDeliveryLocation must be used within LocationProvider')
  }
  return context
}

export default useDeliveryLocation
