package mx.edu.utez.parkalert.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import mx.edu.utez.parkalert.ParkAlertApplication

/**
 * Revisión en segundo plano (cada 15 min, el mínimo de Android) de las notificaciones:
 * - Anfitrión: lugares ocupados en sus estacionamientos.
 * - Cliente: lugares libres cerca de su última ubicación.
 */
class NotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as ParkAlertApplication).appContainer
        val session = container.userPreferencesRepository.currentSession()
        return if (container.notifier.check(session).isSuccess) Result.success() else Result.retry()
    }

    companion object {
        const val WORK_NAME = "notifications"
    }
}
