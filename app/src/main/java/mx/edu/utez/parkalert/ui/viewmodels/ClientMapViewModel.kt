package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.local.entity.ParkingType
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository

enum class ParkingFilter { ALL, GRATIS, PRIVADO }

enum class ViewMode { MAP, LIST }

private data class MapControls(
    val filter: ParkingFilter = ParkingFilter.ALL,
    val query: String = "",
    val viewMode: ViewMode = ViewMode.MAP,
    val selectedId: Long? = null,
    val location: GeoPoint? = null,
    val isUsingGps: Boolean = false,
    val isRefreshing: Boolean = false,
    val movementDetected: Boolean = false,
    val errorMessage: String? = null
)

data class ClientMapUiState(
    val parkings: List<Parking> = emptyList(),
    val availableCount: Int = 0,
    val filter: ParkingFilter = ParkingFilter.ALL,
    val query: String = "",
    val viewMode: ViewMode = ViewMode.MAP,
    val selected: Parking? = null,
    val location: GeoPoint? = null,
    val isUsingGps: Boolean = false,
    val isRefreshing: Boolean = false,
    val movementDetected: Boolean = false,
    val errorMessage: String? = null
)

class ClientMapViewModel(
    private val parkingRepository: ParkingRepository,
    private val locationRepository: LocationRepository
) : ViewModel() {

    private val controls = MutableStateFlow(MapControls())

    val uiState: StateFlow<ClientMapUiState> =
        combine(parkingRepository.observeAll(), controls) { all, c ->
            val available = all.filter { it.isAvailable }
            val visible = available.filter { parking ->
                val matchesFilter = when (c.filter) {
                    ParkingFilter.ALL -> true
                    ParkingFilter.GRATIS -> parking.parkingType == ParkingType.CALLE
                    ParkingFilter.PRIVADO -> parking.parkingType == ParkingType.PRIVADO
                }
                val query = c.query.trim()
                val matchesQuery = query.isEmpty() ||
                    parking.title.contains(query, ignoreCase = true) ||
                    parking.reference.contains(query, ignoreCase = true)
                matchesFilter && matchesQuery
            }
            ClientMapUiState(
                parkings = visible,
                availableCount = available.size,
                filter = c.filter,
                query = c.query,
                viewMode = c.viewMode,
                // Si no hay uno seleccionado se muestra el más cercano (como en el prototipo)
                selected = visible.firstOrNull { it.id == c.selectedId } ?: visible.firstOrNull(),
                location = c.location,
                isUsingGps = c.isUsingGps,
                isRefreshing = c.isRefreshing,
                movementDetected = c.movementDetected,
                errorMessage = c.errorMessage
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientMapUiState())

    /** Lee el GPS y consulta GET /estacionamientos?lat=..&lng=.. */
    fun refresh() {
        viewModelScope.launch {
            controls.update { it.copy(isRefreshing = true) }
            val gps = locationRepository.getCurrentLocation()
            val point = gps ?: controls.value.location ?: LocationRepository.DEFAULT
            controls.update { it.copy(location = point, isUsingGps = gps != null || it.isUsingGps) }
            val result = parkingRepository.refreshNearby(point.lat, point.lng)
            controls.update {
                it.copy(isRefreshing = false, errorMessage = result.exceptionOrNull()?.message)
            }
        }
    }

    fun setFilter(filter: ParkingFilter) = controls.update { it.copy(filter = filter, selectedId = null) }

    fun setQuery(query: String) = controls.update { it.copy(query = query, selectedId = null) }

    fun toggleViewMode() = controls.update {
        it.copy(viewMode = if (it.viewMode == ViewMode.MAP) ViewMode.LIST else ViewMode.MAP)
    }

    fun select(parking: Parking) = controls.update { it.copy(selectedId = parking.id) }

    /** El acelerómetro detectó que el usuario bajó del auto y empezó a caminar. */
    fun onMovementDetected() = controls.update { it.copy(movementDetected = true) }

    fun dismissMovement() = controls.update { it.copy(movementDetected = false) }

    fun errorShown() = controls.update { it.copy(errorMessage = null) }
}
