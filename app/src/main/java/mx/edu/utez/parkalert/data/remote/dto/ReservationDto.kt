package mx.edu.utez.parkalert.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ReservationDto(
    val id: Long,
    @SerializedName("parking_id") val parkingId: Long,
    @SerializedName("parking_title") val parkingTitle: String?,
    @SerializedName("owner_id") val ownerId: Long?,
    @SerializedName("client_id") val clientId: Long,
    @SerializedName("client_name") val clientName: String?,
    @SerializedName("car_model") val carModel: String?,
    @SerializedName("car_plate") val carPlate: String?,
    val status: String?,
    @SerializedName("billing_type") val billingType: String?,
    val price: Double?,
    @SerializedName("created_at") val createdAt: String?
)

data class ReserveRequest(
    @SerializedName("client_id") val clientId: Long
)

data class ReservationStatusRequest(
    val status: String
)
