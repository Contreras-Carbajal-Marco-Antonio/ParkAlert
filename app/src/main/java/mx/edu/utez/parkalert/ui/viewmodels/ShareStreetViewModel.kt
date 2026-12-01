package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.data.local.entity.ParkingType
import mx.edu.utez.parkalert.data.remote.dto.ParkingRequest
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository

data class ShareStreetUiState(
    val location: GeoPoint? = null,
    val isUsingGps: Boolean = false,
    val isLocating: Boolean = false,
    val isPublishing: Boolean = false,
    val published: Boolean = false,
    val message: String? = null
)

/** "Liberar lugar en calle": el cliente publica un espacio gratuito con su GPS. */
class ShareStreetViewModel(
    private val parkingRepository: ParkingRepository,
    private val locationRepository: LocationRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val session: StateFlow<UserSession> = preferencesRepository.session
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSession())

    private val _uiState = MutableStateFlow(ShareStreetUiState())
    val uiState: StateFlow<ShareStreetUiState> = _uiState.asStateFlow()

    init {
        locate()
    }

    fun locate() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true) }
            val gps = locationRepository.getCurrentLocation()
            _uiState.update {
                it.copy(
                    isLocating = false,
                    location = gps ?: it.location ?: LocationRepository.DEFAULT,
                    isUsingGps = gps != null
                )
            }
        }
    }

    /** POST /estacionamientos (Vía Pública) */
    fun publish(title: String, availabilityLabel: String, reference: String) {
        if (title.isBlank() || reference.isBlank()) {
            _uiState.update { it.copy(message = "Completa la calle y las señas de tu auto") }
            return
        }
        val point = _uiState.value.location ?: LocationRepository.DEFAULT
        val request = ParkingRequest(
            ownerId = session.value.userId,
            title = title.trim(),
            parkingType = ParkingType.CALLE,
            billingType = BillingType.GRATIS,
            price = 0.0,
            totalSpots = 1,
            lat = point.lat,
            lng = point.lng,
            reference = reference.trim(),
            availabilityLabel = availabilityLabel
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isPublishing = true) }
            parkingRepository.createParking(request)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            published = true,
                            message = "¡Espacio publicado! Ya es visible en el mapa."
                        )
                    }
                }
                .onFailure { error -> _uiState.update { it.copy(isPublishing = false, message = error.message) } }
        }
    }

    fun publishedHandled() = _uiState.update { it.copy(published = false) }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
