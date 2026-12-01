package mx.edu.utez.parkalert.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ParkingDto(
    val id: Long,
    @SerializedName("owner_id") val ownerId: Long,
    @SerializedName("owner_name") val ownerName: String?,
    val title: String?,
    @SerializedName("parking_type") val parkingType: String?,
    @SerializedName("billing_type") val billingType: String?,
    val price: Double?,
    @SerializedName("total_spots") val totalSpots: Int?,
    @SerializedName("available_spots") val availableSpots: Int?,
    @SerializedName("is_open") val isOpen: Boolean?,
    val lat: Double?,
    val lng: Double?,
    val reference: String?,
    @SerializedName("availability_label") val availabilityLabel: String?,
    @SerializedName("updated_at") val updatedAt: String?,
    @SerializedName("distance_m") val distanceMeters: Double?
)

/** Cuerpo para crear (POST) o editar (PUT) un estacionamiento. */
data class ParkingRequest(
    @SerializedName("owner_id") val ownerId: Long? = null,
    val title: String,
    @SerializedName("parking_type") val parkingType: String? = null,
    @SerializedName("billing_type") val billingType: String,
    val price: Double,
    @SerializedName("total_spots") val totalSpots: Int,
    val lat: Double,
    val lng: Double,
    val reference: String,
    @SerializedName("availability_label") val availabilityLabel: String? = null
)

data class ParkingStatusRequest(
    @SerializedName("is_open") val isOpen: Boolean
)

data class ParkingSpotsRequest(
    @SerializedName("available_spots") val availableSpots: Int
)
