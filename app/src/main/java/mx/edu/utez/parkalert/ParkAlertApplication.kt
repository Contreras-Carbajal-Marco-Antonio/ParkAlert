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
        val reservations = NotificationChannel(
            CHANNEL_RESERVATIONS,
            "Lugares ocupados",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos al anfitrión cuando un conductor ocupa uno de sus lugares"
        }
        val nearby = NotificationChannel(
            CHANNEL_NEARBY,
            "Lugares cerca de ti",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos al conductor cuando hay estacionamientos libres cerca"
        }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannels(listOf(reservations, nearby))
    }

    companion object {
        const val CHANNEL_RESERVATIONS = "reservations"
        const val CHANNEL_NEARBY = "nearby_parkings"
    }
}
