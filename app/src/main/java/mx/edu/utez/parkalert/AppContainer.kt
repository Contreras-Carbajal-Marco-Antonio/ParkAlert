package mx.edu.utez.parkalert

import android.content.Context
import mx.edu.utez.parkalert.data.local.AppDatabase
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.remote.ApiService
import mx.edu.utez.parkalert.data.remote.RetrofitClient
import mx.edu.utez.parkalert.data.repository.AuthRepository
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository
import mx.edu.utez.parkalert.data.repository.ReservationRepository
import mx.edu.utez.parkalert.notifications.ParkAlertNotifier
import mx.edu.utez.parkalert.workers.WorkScheduler

/** Contenedor de dependencias (inyección manual) compartido por toda la app. */
class AppContainer(context: Context) {
    private val database = AppDatabase.getInstance(context)
    val userPreferencesRepository = UserPreferencesRepository(context)
    val apiService: ApiService = RetrofitClient.apiService
    val workScheduler = WorkScheduler(context)
    val locationRepository = LocationRepository(context)

    val authRepository = AuthRepository(
        apiService = apiService,
        preferencesRepository = userPreferencesRepository,
        database = database,
        workScheduler = workScheduler
    )

    val parkingRepository = ParkingRepository(
        apiService = apiService,
        parkingDao = database.parkingDao(),
        reservationDao = database.reservationDao()
    )

    val reservationRepository = ReservationRepository(
        apiService = apiService,
        reservationDao = database.reservationDao(),
        parkingRepository = parkingRepository
    )

    val notifier = ParkAlertNotifier(
        context = context,
        preferences = userPreferencesRepository,
        parkingRepository = parkingRepository,
        reservationRepository = reservationRepository,
        locationRepository = locationRepository
    )
}
