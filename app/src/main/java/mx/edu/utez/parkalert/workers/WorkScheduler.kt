package mx.edu.utez.parkalert.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import mx.edu.utez.parkalert.data.local.UserSession
import java.util.concurrent.TimeUnit

/** Programa y cancela los trabajos en segundo plano según la sesión activa. */
class WorkScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context)

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun scheduleFor(session: UserSession) {
        val syncRequest = PeriodicWorkRequestBuilder<SyncParkingsWorker>(15, TimeUnit.MINUTES)
            .setConstraints(networkConstraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            SyncParkingsWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            syncRequest
        )

        // Notificaciones para los dos roles (anfitrión: lugares ocupados; cliente: lugares cerca)
        workManager.cancelUniqueWork(LEGACY_RESERVATIONS_WORK)
        val notificationRequest = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES)
            .setConstraints(networkConstraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            NotificationWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            notificationRequest
        )
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(SyncParkingsWorker.WORK_NAME)
        workManager.cancelUniqueWork(NotificationWorker.WORK_NAME)
        workManager.cancelUniqueWork(LEGACY_RESERVATIONS_WORK)
    }

    private companion object {
        /** Nombre del trabajo de versiones anteriores (solo avisaba al anfitrión). */
        const val LEGACY_RESERVATIONS_WORK = "reservation_notifications"
    }
}
