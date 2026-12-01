package mx.edu.utez.parkalert.data.repository

import kotlinx.coroutines.flow.Flow
import mx.edu.utez.parkalert.data.local.dao.ReservationDao
import mx.edu.utez.parkalert.data.local.entity.Reservation
import mx.edu.utez.parkalert.data.local.entity.ReservationStatus
import mx.edu.utez.parkalert.data.remote.ApiService
import mx.edu.utez.parkalert.data.remote.dto.ReservationDto
import mx.edu.utez.parkalert.data.remote.dto.ReservationStatusRequest
import mx.edu.utez.parkalert.data.remote.dto.ReserveRequest

class ReservationRepository(
    private val apiService: ApiService,
    private val reservationDao: ReservationDao,
    private val parkingRepository: ParkingRepository
) {
    fun observeClientReservations(clientId: Long): Flow<List<Reservation>> =
        reservationDao.observeByClient(clientId)

    fun observeOwnerReservations(ownerId: Long): Flow<List<Reservation>> =
        reservationDao.observeByOwner(ownerId)

    /** READ: GET /reservas?client_id= */
    suspend fun refreshClientReservations(clientId: Long): Result<Unit> =
        safeApiCall { apiService.getClientReservations(clientId) }
            .map { response -> reservationDao.replaceAll(response.items.orEmpty().map { it.toEntity() }) }

    /** READ: GET /anfitrion/{id}/reservas (sin tocar la caché, lo usa el worker). */
    suspend fun fetchOwnerReservations(ownerId: Long): Result<List<ReservationDto>> =
        safeApiCall { apiService.getOwnerReservations(ownerId) }.map { it.items.orEmpty() }

    /** READ: GET /anfitrion/{id}/reservas */
    suspend fun refreshOwnerReservations(ownerId: Long): Result<Unit> =
        fetchOwnerReservations(ownerId)
            .map { items -> reservationDao.replaceAll(items.map { it.toEntity() }) }

    /** CREATE + UPDATE: PUT /estacionamientos/{id}/reservar (descuenta un cupo). */
    suspend fun reserve(parkingId: Long, clientId: Long): Result<Reservation> =
        safeApiCall { apiService.reserveParking(parkingId, ReserveRequest(clientId)) }
            .map { dto ->
                val reservation = dto.toEntity()
                reservationDao.upsert(reservation)
                parkingRepository.refreshParking(parkingId)
                reservation
            }

    /** UPDATE: PUT /reservas/{id} (estado ESTACIONADO) */
    suspend fun confirmArrival(reservationId: Long): Result<Reservation> =
        safeApiCall {
            apiService.updateReservationStatus(reservationId, ReservationStatusRequest(ReservationStatus.ESTACIONADO))
        }.map { dto -> dto.toEntity().also { reservationDao.upsert(it) } }

    /** DELETE: DELETE /reservas/{id} (cancelar o finalizar, libera un cupo). */
    suspend fun release(reservationId: Long): Result<Unit> =
        safeApiCall { apiService.deleteReservation(reservationId) }
            .map { response ->
                val parkingId = response.parkingId ?: reservationDao.getById(reservationId)?.parkingId
                reservationDao.deleteById(reservationId)
                if (parkingId != null) parkingRepository.refreshParking(parkingId)
            }
}
