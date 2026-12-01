package mx.edu.utez.parkalert

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import org.maplibre.android.MapLibre

class ParkAlertApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        MapLibre.getInstance(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val channel = NotificationChannel(
            CHANNEL_RESERVATIONS,
            "Reservas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos cuando un conductor reserva uno de tus lugares"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_RESERVATIONS = "reservations"
    }
}
