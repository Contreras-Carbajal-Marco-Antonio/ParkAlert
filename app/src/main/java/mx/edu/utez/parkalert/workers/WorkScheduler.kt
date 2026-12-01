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

        if (session.isAdmin) {
            val notificationRequest = PeriodicWorkRequestBuilder<ReservationNotificationWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                ReservationNotificationWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                notificationRequest
            )
        } else {
            workManager.cancelUniqueWork(ReservationNotificationWorker.WORK_NAME)
        }
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(SyncParkingsWorker.WORK_NAME)
        workManager.cancelUniqueWork(ReservationNotificationWorker.WORK_NAME)
    }
}
