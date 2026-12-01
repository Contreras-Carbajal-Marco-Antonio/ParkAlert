package mx.edu.utez.parkalert.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.first
import mx.edu.utez.parkalert.MainActivity
import mx.edu.utez.parkalert.ParkAlertApplication
import mx.edu.utez.parkalert.R
import mx.edu.utez.parkalert.data.local.UserPreferencesRepository
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.repository.GeoPoint
import mx.edu.utez.parkalert.data.repository.LocationRepository
import mx.edu.utez.parkalert.data.repository.ParkingRepository
import mx.edu.utez.parkalert.data.repository.ReservationRepository
import kotlin.math.roundToInt

/**
 * Revisa la API y muestra las notificaciones de la app:
 * - Anfitrión: "Se ocupó un lugar" cuando un conductor reserva uno de sus espacios.
 * - Cliente: "Hay lugares libres cerca" cuando aparece un estacionamiento disponible cerca de él.
 *
 * Lo usan el worker en segundo plano (cada 15 min) y la revisión con la app abierta (cada 30 s).
 */
class ParkAlertNotifier(
    private val context: Context,
    private val preferences: UserPreferencesRepository,
    private val parkingRepository: ParkingRepository,
    private val reservationRepository: ReservationRepository,
    private val locationRepository: LocationRepository
) {

    /** Revisa lo que corresponde según el rol de la sesión. */
    suspend fun check(session: UserSession): Result<Unit> = when {
        !session.isLoggedIn -> Result.success(Unit)
        session.isAdmin -> checkOccupiedSpots(session)
        else -> checkNearbyParkings(session)
    }

    // ---------------------------------------------------------------------
    // Anfitrión: lugares ocupados
    // ---------------------------------------------------------------------
    private suspend fun checkOccupiedSpots(session: UserSession): Result<Unit> {
        val reservations = reservationRepository.fetchOwnerReservations(session.userId)
            .getOrElse { return Result.failure(it) }

        val known = preferences.knownReservationIds()
        // La primera revisión solo registra las reservas que ya existían, sin notificar
        if (INITIALIZED_MARKER in known) {
            reservations
                .filter { it.id.toString() !in known }
                .forEach { reservation ->
                    val vehicle = listOfNotNull(
                        reservation.carModel?.takeIf { it.isNotBlank() },
                        reservation.carPlate?.takeIf { it.isNotBlank() }?.let { "($it)" }
                    ).joinToString(" ")
                    val driver = reservation.clientName?.takeIf { it.isNotBlank() } ?: "Un conductor"
                    show(
                        channel = ParkAlertApplication.CHANNEL_RESERVATIONS,
                        tag = TAG_RESERVATION,
                        id = reservation.id.toInt(),
                        title = "Se ocupó un lugar en ${reservation.parkingTitle.orEmpty()}",
                        text = if (vehicle.isEmpty()) "$driver va en camino." else "$driver va en camino en $vehicle."
                    )
                }
        }
        preferences.saveKnownReservationIds(reservations.map { it.id.toString() }.toSet() + INITIALIZED_MARKER)
        return Result.success(Unit)
    }

    // ---------------------------------------------------------------------
    // Cliente: lugares libres cerca
    // ---------------------------------------------------------------------
    private suspend fun checkNearbyParkings(session: UserSession): Result<Unit> {
        // Con la app abierta se usa el GPS en vivo; en segundo plano, la última ubicación guardada
        val point = locationRepository.lastKnown
            ?: preferences.lastLocation()?.let { (lat, lng) -> GeoPoint(lat, lng) }
            ?: return Result.success(Unit) // sin ubicación no se puede saber qué está cerca
        preferences.saveLastLocation(point.lat, point.lng)

        parkingRepository.refreshNearby(point.lat, point.lng).getOrElse { return Result.failure(it) }

        val nearby = parkingRepository.observeAll().first()
            .filter { it.isAvailable && it.ownerId != session.userId }
            .map { it to LocationRepository.distanceMeters(point, GeoPoint(it.lat, it.lng)) }
            .filter { (_, distance) -> distance <= NEARBY_RADIUS_METERS }
            .sortedBy { (_, distance) -> distance }

        val notified = preferences.notifiedNearbyIds()
        val newOnes = nearby.filter { (parking, _) -> parking.id.toString() !in notified }
        if (newOnes.isNotEmpty()) {
            val (closest, distance) = newOnes.first()
            val title = if (newOnes.size == 1) {
                "Hay un lugar libre cerca de ti"
            } else {
                "Hay ${newOnes.size} lugares libres cerca de ti"
            }
            show(
                channel = ParkAlertApplication.CHANNEL_NEARBY,
                tag = TAG_NEARBY,
                id = 0,
                title = title,
                text = "${describe(closest)} a ${formatDistance(distance)}."
            )
        }
        // Solo se recuerdan los que siguen cerca y libres: si uno se ocupa y se vuelve a liberar, se avisa otra vez
        preferences.saveNotifiedNearbyIds(nearby.map { (parking, _) -> parking.id.toString() }.toSet())
        return Result.success(Unit)
    }

    private fun describe(parking: Parking): String =
        if (parking.isStreet) "${parking.title} (calle, gratis)" else parking.title

    private fun formatDistance(meters: Float): String =
        if (meters < 1000) "${(meters / 10).roundToInt() * 10} m" else "%.1f km".format(meters / 1000)

    // ---------------------------------------------------------------------
    @SuppressLint("MissingPermission")
    private fun show(channel: String, tag: String, id: Int, title: String, text: String) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_parking_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(tag, id, notification)
    }

    private companion object {
        const val INITIALIZED_MARKER = "initialized"
        const val TAG_RESERVATION = "reservation"
        const val TAG_NEARBY = "nearby"
        const val NEARBY_RADIUS_METERS = 1_000f
    }
}
