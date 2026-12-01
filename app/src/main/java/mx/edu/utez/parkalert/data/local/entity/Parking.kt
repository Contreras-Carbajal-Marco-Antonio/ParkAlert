package mx.edu.utez.parkalert.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Estacionamiento publicado por un anfitrión (tabla estacionamientos en la API).
 * Se guarda en Room como caché local para mostrarlo aunque no haya conexión.
 */
@Entity(tableName = "parkings")
data class Parking(
    @PrimaryKey val id: Long,
    val ownerId: Long,
    val ownerName: String,
    val title: String,
    val billingType: String,          // GRATIS | POR_HORA | TIEMPO_LIBRE
    val price: Double,
    val totalSpots: Int,
    val availableSpots: Int,
    val isOpen: Boolean,
    val lat: Double,
    val lng: Double,
    val reference: String,
    val updatedAt: String?,
    val distanceMeters: Double?
) {
    val isAvailable: Boolean get() = isOpen && availableSpots > 0
}

object BillingType {
    const val GRATIS = "GRATIS"
    const val POR_HORA = "POR_HORA"
    const val TIEMPO_LIBRE = "TIEMPO_LIBRE"
}
