package mx.edu.utez.parkalert.ui.viewmodels

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import mx.edu.utez.parkalert.AppContainer
import mx.edu.utez.parkalert.ParkAlertApplication

/**
 * Fábrica única de ViewModels: obtiene las dependencias del [AppContainer]
 * (equivalente al ViewModelProvider.Factory del proyecto base).
 */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            AuthViewModel(container().authRepository)
        }
        initializer {
            RecoveryViewModel(container().authRepository)
        }
        initializer {
            ClientMapViewModel(
                parkingRepository = container().parkingRepository,
                locationRepository = container().locationRepository
            )
        }
        initializer {
            ParkingDetailViewModel(
                savedStateHandle = createSavedStateHandle(),
                parkingRepository = container().parkingRepository,
                reservationRepository = container().reservationRepository,
                preferencesRepository = container().userPreferencesRepository,
                locationRepository = container().locationRepository
            )
        }
        initializer {
            ReservationsViewModel(
                reservationRepository = container().reservationRepository,
                authRepository = container().authRepository,
                preferencesRepository = container().userPreferencesRepository
            )
        }
        initializer {
            ShareStreetViewModel(
                parkingRepository = container().parkingRepository,
                locationRepository = container().locationRepository,
                preferencesRepository = container().userPreferencesRepository
            )
        }
        initializer {
            AdminDashboardViewModel(
                parkingRepository = container().parkingRepository,
                reservationRepository = container().reservationRepository,
                preferencesRepository = container().userPreferencesRepository
            )
        }
        initializer {
            ParkingFormViewModel(
                savedStateHandle = createSavedStateHandle(),
                parkingRepository = container().parkingRepository,
                locationRepository = container().locationRepository,
                preferencesRepository = container().userPreferencesRepository
            )
        }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ParkAlertApplication).appContainer
