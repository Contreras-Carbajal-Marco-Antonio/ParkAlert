package mx.edu.utez.parkalert.data.repository

import kotlinx.coroutines.flow.Flow
import mx.edu.utez.parkalert.data.local.dao.ParkingDao
import mx.edu.utez.parkalert.data.local.dao.ReservationDao
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.remote.ApiService
import mx.edu.utez.parkalert.data.remote.dto.ParkingRequest
import mx.edu.utez.parkalert.data.remote.dto.ParkingSpotsRequest
import mx.edu.utez.parkalert.data.remote.dto.ParkingStatusRequest

/**
 * Fuente única de verdad de los estacionamientos:
 * la UI observa Room y este repositorio sincroniza Room con la API.
 */
class ParkingRepository(
    private val apiService: ApiService,
    private val parkingDao: ParkingDao,
    private val reservationDao: ReservationDao
) {
    fun observeAll(): Flow<List<Parking>> = parkingDao.observeAll()

    fun observeByOwner(ownerId: Long): Flow<List<Parking>> = parkingDao.observeByOwner(ownerId)

    fun observeParking(id: Long): Flow<Parking?> = parkingDao.observeById(id)

    /** READ: GET /estacionamientos?lat=..&lng=.. */
    suspend fun refreshNearby(lat: Double?, lng: Double?): Result<Unit> =
        safeApiCall { apiService.getNearbyParkings(lat?.roundCoordinate(), lng?.roundCoordinate()) }
            .map { response -> parkingDao.replaceAll(response.items.orEmpty().map { it.toEntity() }) }

    /** READ: GET /anfitrion/{id}/espacios */
    suspend fun refreshOwnerParkings(ownerId: Long): Result<Unit> =
        safeApiCall { apiService.getOwnerParkings(ownerId) }
            .map { response -> parkingDao.replaceAll(response.items.orEmpty().map { it.toEntity() }) }

    /** READ: GET /estacionamientos/{id} */
    suspend fun refreshParking(id: Long, lat: Double? = null, lng: Double? = null): Result<Parking> {
        val result = safeApiCall { apiService.getParking(id, lat?.roundCoordinate(), lng?.roundCoordinate()) }
        result.exceptionOrNull()?.let { error ->
            if (error is ApiException && error.httpCode == 404) parkingDao.deleteById(id)
        }
        return result.map { saveKeepingDistance(it.toEntity()) }
    }

    /** CREATE: POST /estacionamientos */
    suspend fun createParking(request: ParkingRequest): Result<Parking> =
        safeApiCall { apiService.createParking(request.withRoundedCoordinates()) }
            .map { dto -> dto.toEntity().also { parkingDao.upsert(it) } }

    /** UPDATE: PUT /estacionamientos/{id} */
    suspend fun updateParking(id: Long, request: ParkingRequest): Result<Parking> =
        safeApiCall { apiService.updateParking(id, request.withRoundedCoordinates()) }
            .map { saveKeepingDistance(it.toEntity()) }

    private fun ParkingRequest.withRoundedCoordinates() =
        copy(lat = lat.roundCoordinate(), lng = lng.roundCoordinate())

    /** DELETE: DELETE /estacionamientos/{id} */
    suspend fun deleteParking(id: Long): Result<Unit> =
        safeApiCall { apiService.deleteParking(id) }.map {
            parkingDao.deleteById(id)
            reservationDao.deleteByParking(id)
        }

    /** UPDATE: PUT /estacionamientos/{id}/estado */
    suspend fun setOpen(id: Long, isOpen: Boolean): Result<Parking> =
        safeApiCall { apiService.setParkingStatus(id, ParkingStatusRequest(isOpen)) }
            .map { saveKeepingDistance(it.toEntity()) }

    /** UPDATE: PUT /estacionamientos/{id}/cupos */
    suspend fun setAvailableSpots(id: Long, availableSpots: Int): Result<Parking> =
        safeApiCall { apiService.setParkingSpots(id, ParkingSpotsRequest(availableSpots)) }
            .map { saveKeepingDistance(it.toEntity()) }

    /** Guarda en Room conservando la distancia calculada previamente si el servidor no la envió. */
    private suspend fun saveKeepingDistance(parking: Parking): Parking {
        val previous = parkingDao.getById(parking.id)
        val merged = if (parking.distanceMeters == null) {
            parking.copy(distanceMeters = previous?.distanceMeters)
        } else {
            parking
        }
        parkingDao.upsert(merged)
        return merged
    }
}
