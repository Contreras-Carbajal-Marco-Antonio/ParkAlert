package mx.edu.utez.parkalert.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.local.entity.ParkingType
import mx.edu.utez.parkalert.data.local.entity.Reservation
import mx.edu.utez.parkalert.data.local.entity.ReservationStatus
import mx.edu.utez.parkalert.data.remote.dto.MessageResponse
import mx.edu.utez.parkalert.data.remote.dto.ParkingDto
import mx.edu.utez.parkalert.data.remote.dto.ReservationDto
import mx.edu.utez.parkalert.data.remote.dto.UserDto
import retrofit2.HttpException
import java.io.IOException

/** Error con un mensaje listo para mostrarse al usuario. */
class ApiException(message: String, val httpCode: Int? = null) : Exception(message)

/**
 * Ejecuta una llamada a la API y convierte cualquier error en un [Result.failure]
 * con un mensaje entendible (el "message" que regresa el backend cuando existe).
 */
suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        Result.failure(ApiException(parseErrorMessage(e), e.code()))
    } catch (e: IOException) {
        Result.failure(ApiException("No se pudo conectar con el servidor de ParkAlert. Revisa tu conexión."))
    } catch (e: Exception) {
        Result.failure(ApiException(e.message ?: "Ocurrió un error inesperado"))
    }
}

private fun parseErrorMessage(e: HttpException): String {
    val body = try {
        e.response()?.errorBody()?.string()
    } catch (_: Exception) {
        null
    }
    val message = try {
        Gson().fromJson(body, MessageResponse::class.java)?.message
    } catch (_: Exception) {
        null
    }
    return message ?: "Error del servidor (${e.code()})"
}

/** Redondea coordenadas a 6 decimales (~10 cm), suficiente y compatible con NUMBER(10,7). */
fun Double.roundCoordinate(): Double = kotlin.math.round(this * 1_000_000) / 1_000_000

// ---------------------------------------------------------------------
// Conversión DTO (API) -> Entidad (Room) / Sesión (DataStore)
// ---------------------------------------------------------------------
fun ParkingDto.toEntity(fallbackDistance: Double? = null): Parking = Parking(
    id = id,
    ownerId = ownerId,
    ownerName = ownerName.orEmpty(),
    title = title.orEmpty(),
    parkingType = parkingType ?: ParkingType.PRIVADO,
    billingType = billingType ?: BillingType.POR_HORA,
    price = price ?: 0.0,
    totalSpots = totalSpots ?: 0,
    availableSpots = availableSpots ?: 0,
    isOpen = isOpen ?: false,
    lat = lat ?: 0.0,
    lng = lng ?: 0.0,
    reference = reference.orEmpty(),
    availabilityLabel = availabilityLabel,
    updatedAt = updatedAt,
    distanceMeters = distanceMeters ?: fallbackDistance
)

fun ReservationDto.toEntity(): Reservation = Reservation(
    id = id,
    parkingId = parkingId,
    parkingTitle = parkingTitle.orEmpty(),
    ownerId = ownerId ?: 0,
    clientId = clientId,
    clientName = clientName.orEmpty(),
    carModel = carModel.orEmpty(),
    carPlate = carPlate.orEmpty(),
    status = status ?: ReservationStatus.EN_CAMINO,
    billingType = billingType ?: BillingType.POR_HORA,
    price = price ?: 0.0,
    createdAt = createdAt
)

fun UserDto.toSession(): UserSession = UserSession(
    isLoggedIn = true,
    userId = id,
    name = name.orEmpty(),
    email = email.orEmpty(),
    phone = phone.orEmpty(),
    role = role.orEmpty(),
    carModel = carModel.orEmpty(),
    carPlate = carPlate.orEmpty(),
    businessName = businessName.orEmpty()
)
