package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.local.entity.Reservation
import mx.edu.utez.parkalert.data.repository.ParkingRepository
import mx.edu.utez.parkalert.data.repository.ReservationRepository

private data class DashboardStatus(
    val isRefreshing: Boolean = false,
    val busyParkingId: Long? = null,
    val busyReservationId: Long? = null,
    val pendingDelete: Parking? = null,
    val message: String? = null
)

data class AdminDashboardUiState(
    val session: UserSession = UserSession(),
    val parkings: List<Parking> = emptyList(),
    val reservations: List<Reservation> = emptyList(),
    val isRefreshing: Boolean = false,
    val busyParkingId: Long? = null,
    val busyReservationId: Long? = null,
    val pendingDelete: Parking? = null,
    val message: String? = null
)

/** Panel del Anfitrión: sus estacionamientos (READ/UPDATE/DELETE) y los clientes en camino. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminDashboardViewModel(
    private val parkingRepository: ParkingRepository,
    private val reservationRepository: ReservationRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val status = MutableStateFlow(DashboardStatus())

    private val ownerData = preferencesRepository.session.flatMapLatest { session ->
        combine(
            parkingRepository.observeByOwner(session.userId),
            reservationRepository.observeOwnerReservations(session.userId)
        ) { parkings, reservations -> Triple(session, parkings, reservations) }
    }

    val uiState: StateFlow<AdminDashboardUiState> =
        combine(ownerData, status) { (session, parkings, reservations), s ->
            AdminDashboardUiState(
                session = session,
                parkings = parkings,
                reservations = reservations,
                isRefreshing = s.isRefreshing,
                busyParkingId = s.busyParkingId,
                busyReservationId = s.busyReservationId,
                pendingDelete = s.pendingDelete,
                message = s.message
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminDashboardUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            status.update { it.copy(isRefreshing = true) }
            val ownerId = preferencesRepository.session.first().userId
            val parkingsResult = parkingRepository.refreshOwnerParkings(ownerId)
            val reservationsResult = reservationRepository.refreshOwnerReservations(ownerId)
            val error = parkingsResult.exceptionOrNull() ?: reservationsResult.exceptionOrNull()
            status.update { it.copy(isRefreshing = false, message = error?.message) }
        }
    }

    /** Interruptor LIBRE / OCUPADO -> PUT /estacionamientos/{id}/estado */
    fun toggleStatus(parking: Parking) {
        val willOpen = !parking.isOpen
        val successMessage = if (willOpen) {
            "Estacionamiento visible para conductores"
        } else {
            "Estacionamiento marcado como ocupado"
        }
        runOnParking(parking.id, successMessage) {
            parkingRepository.setOpen(parking.id, willOpen).map { }
        }
    }

    /** Botones [-] y [+] -> PUT /estacionamientos/{id}/cupos */
    fun adjustSpots(parking: Parking, delta: Int) {
        val next = parking.availableSpots + delta
        if (next < 0 || next > parking.totalSpots) return
        runOnParking(parking.id, null) {
            parkingRepository.setAvailableSpots(parking.id, next).map { }
        }
    }

    fun requestDelete(parking: Parking) = status.update { it.copy(pendingDelete = parking) }

    fun dismissDelete() = status.update { it.copy(pendingDelete = null) }

    /** DELETE /estacionamientos/{id} */
    fun confirmDelete() {
        val parking = status.value.pendingDelete ?: return
        status.update { it.copy(pendingDelete = null) }
        runOnParking(parking.id, "Publicación eliminada correctamente") {
            parkingRepository.deleteParking(parking.id)
        }
    }

    /** "Dar salida (+1)" -> DELETE /reservas/{id} */
    fun releaseClient(reservation: Reservation) {
        if (status.value.busyReservationId != null) return
        viewModelScope.launch {
            status.update { it.copy(busyReservationId = reservation.id) }
            val result = reservationRepository.release(reservation.id)
            status.update {
                it.copy(
                    busyReservationId = null,
                    message = result.exceptionOrNull()?.message ?: "Salida registrada. Cupo liberado en el mapa."
                )
            }
        }
    }

    fun messageShown() = status.update { it.copy(message = null) }

    private fun runOnParking(id: Long, successMessage: String?, action: suspend () -> Result<Unit>) {
        if (status.value.busyParkingId != null) return
        viewModelScope.launch {
            status.update { it.copy(busyParkingId = id) }
            val result = action()
            status.update {
                it.copy(busyParkingId = null, message = result.exceptionOrNull()?.message ?: successMessage)
            }
        }
    }
}
