package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.data.remote.dto.ParkingRequest
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository
import mx.edu.utez.parkalert.navigation.AppRoutes
import mx.edu.utez.parkalert.ui.components.formatPrice

data class ParkingFormUiState(
    val isEdit: Boolean = false,
    val title: String = "",
    val billingType: String = BillingType.POR_HORA,
    val spots: String = "4",
    val price: String = "25",
    val reference: String = "",
    /** Punto elegido con el pin del mapa (al crear se propone la ubicación GPS). */
    val location: GeoPoint? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null
)

/** Formulario Publicar / Editar estacionamiento del Anfitrión. */
class ParkingFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val parkingRepository: ParkingRepository,
    private val locationRepository: LocationRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val parkingId: Long? =
        savedStateHandle.get<Long>(AppRoutes.ParkingForm.ARG_ID)?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(ParkingFormUiState(isEdit = parkingId != null))
    val uiState: StateFlow<ParkingFormUiState> = _uiState.asStateFlow()

    init {
        if (parkingId != null) loadExisting(parkingId) else proposeCurrentLocation()
    }

    private fun loadExisting(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val parking = parkingRepository.observeParking(id).first()
            if (parking == null) {
                _uiState.update { it.copy(isLoading = false, message = "No se encontró el estacionamiento") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = parking.title,
                    billingType = parking.billingType,
                    spots = parking.totalSpots.toString(),
                    price = formatPrice(parking.price),
                    reference = parking.reference,
                    location = GeoPoint(parking.lat, parking.lng)
                )
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value) }

    fun onSpotsChange(value: String) = _uiState.update { it.copy(spots = value.filter(Char::isDigit).take(2)) }

    fun onPriceChange(value: String) = _uiState.update {
        it.copy(price = value.filter { c -> c.isDigit() || c == '.' }.take(7))
    }

    fun onReferenceChange(value: String) = _uiState.update { it.copy(reference = value) }

    /** Igual que el prototipo: al cambiar la modalidad se sugiere un precio. */
    fun onBillingTypeChange(type: String) = _uiState.update {
        val currentPrice = it.price.toDoubleOrNull() ?: 0.0
        val price = when {
            type == BillingType.GRATIS -> "0"
            type == BillingType.POR_HORA && currentPrice == 0.0 -> "25"
            type == BillingType.TIEMPO_LIBRE && currentPrice == 0.0 -> "60"
            else -> it.price
        }
        it.copy(billingType = type, price = price)
    }

    /**
     * Al publicar uno nuevo se propone la ubicación actual como punto de partida del pin.
     * Si no hay GPS o permiso, el anfitrión la elige en el mapa.
     */
    fun proposeCurrentLocation() {
        if (_uiState.value.location != null) return
        viewModelScope.launch {
            val gps = locationRepository.getCurrentLocation() ?: return@launch
            _uiState.update { if (it.location == null) it.copy(location = gps) else it }
        }
    }

    /** Punto donde inicia el selector: lo ya elegido, la última ubicación conocida o la de respaldo. */
    fun pickerStartPoint(): GeoPoint =
        _uiState.value.location ?: locationRepository.lastKnown ?: LocationRepository.DEFAULT

    /** Botón "Mi ubicación" del selector. */
    suspend fun currentLocation(): GeoPoint? = locationRepository.getCurrentLocation()

    /** El anfitrión confirmó el pin en el mapa. */
    fun onLocationPicked(point: GeoPoint) = _uiState.update { it.copy(location = point) }

    fun save() {
        val state = _uiState.value
        val spots = state.spots.toIntOrNull()
        val price = if (state.billingType == BillingType.GRATIS) 0.0 else state.price.toDoubleOrNull()
        val error = when {
            state.title.isBlank() -> "Ingresa el nombre del estacionamiento"
            spots == null || spots !in 1..50 -> "Los lugares deben estar entre 1 y 50"
            price == null || price < 0 -> "Ingresa un precio válido"
            state.reference.isBlank() -> "Agrega una referencia visual"
            state.location == null -> "Elige la ubicación del estacionamiento en el mapa"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(message = error) }
            return
        }
        val point = state.location!!

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val session = preferencesRepository.session.first()
            val request = ParkingRequest(
                ownerId = session.userId,
                title = state.title.trim(),
                billingType = state.billingType,
                price = price!!,
                totalSpots = spots!!,
                lat = point.lat,
                lng = point.lng,
                reference = state.reference.trim()
            )
            val result = if (parkingId != null) {
                parkingRepository.updateParking(parkingId, request)
            } else {
                parkingRepository.createParking(request)
            }
            result
                .onSuccess {
                    val message = if (parkingId != null) {
                        "Estacionamiento actualizado"
                    } else {
                        "¡Estacionamiento publicado y visible en el mapa!"
                    }
                    _uiState.update { it.copy(isSaving = false, saved = true, message = message) }
                }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.message) } }
        }
    }

    fun savedHandled() = _uiState.update { it.copy(saved = false) }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
