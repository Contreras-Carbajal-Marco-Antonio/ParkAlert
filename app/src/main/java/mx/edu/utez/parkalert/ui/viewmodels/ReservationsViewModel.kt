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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.local.entity.Reservation
import mx.edu.utez.parkalert.data.repository.AuthRepository
import mx.edu.utez.parkalert.data.repository.ReservationRepository

private data class ReservationsStatus(
    val isLoading: Boolean = false,
    val busyReservationId: Long? = null,
    val isSavingVehicle: Boolean = false,
    val message: String? = null
)

data class ReservationsUiState(
    val reservations: List<Reservation> = emptyList(),
    val session: UserSession = UserSession(),
    val isLoading: Boolean = false,
    val busyReservationId: Long? = null,
    val isSavingVehicle: Boolean = false,
    val message: String? = null
)

/** Pantalla "Mi Reserva": reservas activas del cliente y datos de su vehículo. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationsViewModel(
    private val reservationRepository: ReservationRepository,
    private val authRepository: AuthRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val status = MutableStateFlow(ReservationsStatus())

    private val reservationsWithSession = preferencesRepository.session.flatMapLatest { session ->
        reservationRepository.observeClientReservations(session.userId).map { session to it }
    }

    val uiState: StateFlow<ReservationsUiState> =
        combine(reservationsWithSession, status) { (session, reservations), s ->
            ReservationsUiState(
                reservations = reservations,
                session = session,
                isLoading = s.isLoading,
                busyReservationId = s.busyReservationId,
                isSavingVehicle = s.isSavingVehicle,
                message = s.message
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReservationsUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            status.update { it.copy(isLoading = true) }
            val session = preferencesRepository.session.first()
            val result = reservationRepository.refreshClientReservations(session.userId)
            status.update { it.copy(isLoading = false, message = result.exceptionOrNull()?.message) }
        }
    }

    /** "Ya llegué al lugar" -> PUT /reservas/{id} (ESTACIONADO) */
    fun confirmArrival(reservationId: Long) {
        runOnReservation(reservationId, "Llegada confirmada. ¡Buen día!") {
            reservationRepository.confirmArrival(reservationId).map { }
        }
    }

    /** "Finalizar y salir" o "Cancelar reserva" -> DELETE /reservas/{id} (+1 cupo) */
    fun release(reservationId: Long, finished: Boolean) {
        val message = if (finished) {
            "Salida registrada. Cupo liberado en el mapa."
        } else {
            "Reserva cancelada. Cupo devuelto."
        }
        runOnReservation(reservationId, message) { reservationRepository.release(reservationId) }
    }

    /** PUT /usuarios/{id}/vehiculo */
    fun updateVehicle(carModel: String, carPlate: String) {
        if (carModel.isBlank() || carPlate.isBlank()) {
            status.update { it.copy(message = "Ingresa el modelo y las placas") }
            return
        }
        viewModelScope.launch {
            status.update { it.copy(isSavingVehicle = true) }
            val session = preferencesRepository.session.first()
            val result = authRepository.updateVehicle(session.userId, carModel, carPlate)
            status.update {
                it.copy(
                    isSavingVehicle = false,
                    message = result.exceptionOrNull()?.message ?: "Datos de vehículo actualizados"
                )
            }
        }
    }

    fun messageShown() = status.update { it.copy(message = null) }

    private fun runOnReservation(id: Long, successMessage: String, action: suspend () -> Result<Unit>) {
        if (status.value.busyReservationId != null) return
        viewModelScope.launch {
            status.update { it.copy(busyReservationId = id) }
            val result = action()
            status.update {
                it.copy(busyReservationId = null, message = result.exceptionOrNull()?.message ?: successMessage)
            }
        }
    }
}
