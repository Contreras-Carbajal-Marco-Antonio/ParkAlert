package mx.edu.utez.parkalert.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import mx.edu.utez.parkalert.ParkAlertApplication
import mx.edu.utez.parkalert.data.repository.LocationRepository

/**
 * Sincroniza periódicamente la caché local (Room) con la API:
 * - Cliente: estacionamientos cercanos a su última ubicación.
 * - Anfitrión: sus estacionamientos publicados.
 */
class SyncParkingsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as ParkAlertApplication).appContainer
        val session = container.userPreferencesRepository.currentSession()
        if (!session.isLoggedIn) return Result.success()

        val syncResult = if (session.isAdmin) {
            container.parkingRepository.refreshOwnerParkings(session.userId)
        } else {
            val point = container.locationRepository.lastKnown ?: LocationRepository.DEFAULT
            container.parkingRepository.refreshNearby(point.lat, point.lng)
        }

        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        const val WORK_NAME = "sync_parkings"
    }
}
