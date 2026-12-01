package mx.edu.utez.parkalert.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Estacionamiento o espacio publicado (tabla estacionamientos en la API).
 * Se guarda en Room como caché local para mostrarlo aunque no haya conexión.
 */
@Entity(tableName = "parkings")
data class Parking(
    @PrimaryKey val id: Long,
    val ownerId: Long,
    val ownerName: String,
    val title: String,
    val parkingType: String,          // PRIVADO | CALLE
    val billingType: String,          // GRATIS | POR_HORA | TIEMPO_LIBRE
    val price: Double,
    val totalSpots: Int,
    val availableSpots: Int,
    val isOpen: Boolean,
    val lat: Double,
    val lng: Double,
    val reference: String,
    val availabilityLabel: String?,   // "Libre ahora", "En 3 min" (lugares en calle)
    val updatedAt: String?,
    val distanceMeters: Double?
) {
    val isStreet: Boolean get() = parkingType == ParkingType.CALLE
    val isAvailable: Boolean get() = isOpen && availableSpots > 0
}

object ParkingType {
    const val PRIVADO = "PRIVADO"
    const val CALLE = "CALLE"
}

object BillingType {
    const val GRATIS = "GRATIS"
    const val POR_HORA = "POR_HORA"
    const val TIEMPO_LIBRE = "TIEMPO_LIBRE"
}
