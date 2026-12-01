package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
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
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository
import mx.edu.utez.parkalert.data.repository.ReservationRepository
import mx.edu.utez.parkalert.navigation.AppRoutes

private data class DetailStatus(
    val isLoading: Boolean = false,
    val isReserving: Boolean = false,
    val reservationCreated: Boolean = false,
    val message: String? = null
)

data class ParkingDetailUiState(
    val parking: Parking? = null,
    val session: UserSession = UserSession(),
    val alreadyReserved: Boolean = false,
    val isLoading: Boolean = false,
    val isReserving: Boolean = false,
    val reservationCreated: Boolean = false,
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ParkingDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val parkingRepository: ParkingRepository,
    private val reservationRepository: ReservationRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository
) : ViewModel() {

    private val parkingId: Long = checkNotNull(savedStateHandle[AppRoutes.ParkingDetail.ARG_ID])

    private val status = MutableStateFlow(DetailStatus())

    private val reservationsWithSession = preferencesRepository.session.flatMapLatest { session ->
        reservationRepository.observeClientReservations(session.userId).map { session to it }
    }

    val uiState: StateFlow<ParkingDetailUiState> = combine(
        parkingRepository.observeParking(parkingId),
        reservationsWithSession,
        status
    ) { parking, (session, reservations), s ->
        ParkingDetailUiState(
            parking = parking,
            session = session,
            alreadyReserved = reservations.any { it.parkingId == parkingId },
            isLoading = s.isLoading,
            isReserving = s.isReserving,
            reservationCreated = s.reservationCreated,
            message = s.message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ParkingDetailUiState())

    init {
        refresh()
    }

    /** GET /estacionamientos/{id} para tener los cupos actualizados. */
    fun refresh() {
        viewModelScope.launch {
            status.update { it.copy(isLoading = true) }
            val session = preferencesRepository.session.first()
            val point = locationRepository.lastKnown
            val result = parkingRepository.refreshParking(parkingId, point?.lat, point?.lng)
            reservationRepository.refreshClientReservations(session.userId)
            status.update { it.copy(isLoading = false, message = result.exceptionOrNull()?.message) }
        }
    }

    /** "¡Reservar lugar / Voy para allá!" */
    fun reserve() {
        if (status.value.isReserving) return
        viewModelScope.launch {
            status.update { it.copy(isReserving = true) }
            val session = preferencesRepository.session.first()
            reservationRepository.reserve(parkingId, session.userId)
                .onSuccess {
                    status.update {
                        it.copy(
                            isReserving = false,
                            reservationCreated = true,
                            message = "¡Lugar apartado! El anfitrión ha sido notificado."
                        )
                    }
                }
                .onFailure { error ->
                    status.update { it.copy(isReserving = false, message = error.message) }
                    // Puede que alguien más haya tomado el último lugar: se actualiza el detalle
                    parkingRepository.refreshParking(parkingId)
                }
        }
    }

    fun reservationHandled() = status.update { it.copy(reservationCreated = false) }

    fun messageShown() = status.update { it.copy(message = null) }
}
