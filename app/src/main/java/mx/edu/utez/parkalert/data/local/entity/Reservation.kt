package mx.edu.utez.parkalert.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Reserva de un cliente sobre un estacionamiento (tabla reservas en la API).
 */
@Entity(tableName = "reservations")
data class Reservation(
    @PrimaryKey val id: Long,
    val parkingId: Long,
    val parkingTitle: String,
    val ownerId: Long,
    val clientId: Long,
    val clientName: String,
    val carModel: String,
    val carPlate: String,
    val status: String,               // EN_CAMINO | ESTACIONADO
    val billingType: String,
    val price: Double,
    val createdAt: String?
)

object ReservationStatus {
    const val EN_CAMINO = "EN_CAMINO"
    const val ESTACIONADO = "ESTACIONADO"
}
