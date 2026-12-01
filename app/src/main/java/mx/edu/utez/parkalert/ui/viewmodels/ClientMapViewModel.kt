package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository
import mx.edu.utez.parkalert.data.repository.ReservationRepository

enum class ViewMode { MAP, LIST }

private data class MapControls(
    val query: String = "",
    val viewMode: ViewMode = ViewMode.MAP,
    val selectedId: Long? = null,
    val location: GeoPoint? = null,
    val isRefreshing: Boolean = false,
    val movementDetected: Boolean = false,
    val errorMessage: String? = null,
    val recenterRequest: Int = 0,
    /** El usuario cerró la tarjeta inferior con la X. */
    val cardDismissed: Boolean = false
)

data class ClientMapUiState(
    val parkings: List<Parking> = emptyList(),
    val query: String = "",
    val viewMode: ViewMode = ViewMode.MAP,
    val selected: Parking? = null,
    /** Lugar que el usuario tocó: solo entonces el mapa lleva la cámara hacia él. */
    val focusedId: Long? = null,
    val location: GeoPoint? = null,
    val isRefreshing: Boolean = false,
    val movementDetected: Boolean = false,
    /** La tarjeta inferior está cerrada (se vuelve a abrir al tocar un lugar). */
    val cardDismissed: Boolean = false,
    val errorMessage: String? = null,
    /** Cambia cada vez que se pide volver a centrar el mapa en el usuario. */
    val recenterRequest: Int = 0
)

class ClientMapViewModel(
    private val parkingRepository: ParkingRepository,
    private val locationRepository: LocationRepository,
    private val reservationRepository: ReservationRepository
) : ViewModel() {

    private val controls = MutableStateFlow(MapControls())

    val uiState: StateFlow<ClientMapUiState> =
        combine(parkingRepository.observeAll(), controls) { all, c ->
            val query = c.query.trim()
            val visible = all.filter { parking ->
                parking.isAvailable && (
                    query.isEmpty() ||
                        parking.title.contains(query, ignoreCase = true) ||
                        parking.reference.contains(query, ignoreCase = true)
                    )
            }
            ClientMapUiState(
                parkings = visible,
                query = c.query,
                viewMode = c.viewMode,
                // Si no hay uno seleccionado se muestra el más cercano (como en el prototipo)
                selected = visible.firstOrNull { it.id == c.selectedId } ?: visible.firstOrNull(),
                focusedId = c.selectedId,
                location = c.location,
                isRefreshing = c.isRefreshing,
                movementDetected = c.movementDetected,
                cardDismissed = c.cardDismissed,
                errorMessage = c.errorMessage,
                recenterRequest = c.recenterRequest
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientMapUiState())

    private var locationJob: Job? = null

    /** Punto con el que se consultó la API por última vez. */
    private var lastQueried: GeoPoint? = null

    /**
     * Lee el GPS, centra el mapa en el usuario y consulta GET /estacionamientos?lat=..&lng=..
     * Sin GPS no se marca al usuario en el mapa; solo se consulta con la última ubicación conocida.
     */
    fun refresh() {
        viewModelScope.launch {
            controls.update { it.copy(isRefreshing = true) }
            val gps = locationRepository.getCurrentLocation()
            val point = gps ?: controls.value.location ?: LocationRepository.DEFAULT
            controls.update {
                it.copy(
                    location = gps ?: it.location,
                    selectedId = null,
                    recenterRequest = it.recenterRequest + 1
                )
            }
            lastQueried = point
            val result = parkingRepository.refreshNearby(point.lat, point.lng)
            controls.update {
                it.copy(isRefreshing = false, errorMessage = result.exceptionOrNull()?.message)
            }
        }
    }

    /** Sigue la ubicación del usuario mientras la pantalla está visible. */
    fun startLocationUpdates() {
        if (locationJob?.isActive == true || !locationRepository.hasPermission()) return
        locationJob = viewModelScope.launch {
            locationRepository.locationUpdates()
                .catch { /* GPS apagado o sin permiso: se queda la última ubicación */ }
                .collect { point ->
                    controls.update { it.copy(location = point) }
                    // Si se movió lo suficiente, se vuelven a pedir los lugares cercanos
                    val last = lastQueried
                    if (last == null || LocationRepository.distanceMeters(last, point) > REQUERY_DISTANCE_METERS) {
                        lastQueried = point
                        parkingRepository.refreshNearby(point.lat, point.lng)
                    }
                }
        }
    }

    fun stopLocationUpdates() {
        locationJob?.cancel()
        locationJob = null
    }

    fun setQuery(query: String) = controls.update { it.copy(query = query, selectedId = null, cardDismissed = false) }

    fun toggleViewMode() = controls.update {
        it.copy(viewMode = if (it.viewMode == ViewMode.MAP) ViewMode.LIST else ViewMode.MAP)
    }

    fun select(parking: Parking) = controls.update { it.copy(selectedId = parking.id, cardDismissed = false) }

    /** Botón X de la tarjeta inferior: deja ver el mapa completo. */
    fun dismissCard() = controls.update { it.copy(cardDismissed = true) }

    /** El acelerómetro detectó que el usuario bajó del auto y empezó a caminar. */
    fun onMovementDetected() = controls.update { it.copy(movementDetected = true) }

    fun dismissMovement() = controls.update { it.copy(movementDetected = false) }

    /** "Liberar mi lugar": registra la salida del estacionamiento (DELETE /reservas/{id}, +1 cupo). */
    fun releaseSpot(reservationId: Long) {
        controls.update { it.copy(movementDetected = false) }
        viewModelScope.launch {
            val result = reservationRepository.release(reservationId)
            controls.update {
                it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Salida registrada. Tu lugar quedó libre.")
            }
        }
    }

    fun errorShown() = controls.update { it.copy(errorMessage = null) }

    private companion object {
        const val REQUERY_DISTANCE_METERS = 300f
    }
}
