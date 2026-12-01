package mx.edu.utez.parkalert.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Las listas de la API vienen envueltas en {"items": [...]}. */
data class ItemsResponse<T>(
    val items: List<T>?
)

data class MessageResponse(
    val message: String?,
    @SerializedName("parking_id") val parkingId: Long? = null
)
