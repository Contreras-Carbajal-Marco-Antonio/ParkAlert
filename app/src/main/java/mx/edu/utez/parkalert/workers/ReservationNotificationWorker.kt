package mx.edu.utez.parkalert.workers

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import mx.edu.utez.parkalert.MainActivity
import mx.edu.utez.parkalert.ParkAlertApplication
import mx.edu.utez.parkalert.R
import mx.edu.utez.parkalert.data.remote.dto.ReservationDto

/**
 * Para el Anfitrión: revisa si hay nuevas reservas en sus estacionamientos
 * y muestra una notificación ("Nuevo conductor en camino").
 */
class ReservationNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as ParkAlertApplication).appContainer
        val preferences = container.userPreferencesRepository
        val session = preferences.currentSession()
        if (!session.isAdmin) return Result.success()

        val reservations = container.reservationRepository
            .fetchOwnerReservations(session.userId)
            .getOrElse { return Result.retry() }

        val known = preferences.knownReservationIds()
        val currentIds = reservations.map { it.id.toString() }.toSet()

        // La primera ejecución solo registra las reservas existentes, sin notificar
        if (INITIALIZED_MARKER in known) {
            reservations
                .filter { it.id.toString() !in known }
                .forEach { showNotification(it) }
        }

        preferences.saveKnownReservationIds(currentIds + INITIALIZED_MARKER)
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun showNotification(reservation: ReservationDto) {
        val granted = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, ParkAlertApplication.CHANNEL_RESERVATIONS)
            .setSmallIcon(R.drawable.ic_parking_notification)
            .setContentTitle("Nuevo conductor en camino")
            .setContentText(
                "${reservation.carModel.orEmpty()} (${reservation.carPlate.orEmpty()}) reservó " +
                    reservation.parkingTitle.orEmpty()
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(reservation.id.toInt(), notification)
    }

    companion object {
        const val WORK_NAME = "reservation_notifications"
        private const val INITIALIZED_MARKER = "initialized"
    }
}
