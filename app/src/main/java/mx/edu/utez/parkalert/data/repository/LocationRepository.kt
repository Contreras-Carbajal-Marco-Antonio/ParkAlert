package mx.edu.utez.parkalert.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

data class GeoPoint(val lat: Double, val lng: Double)

/** Acceso al sensor GPS del teléfono mediante Fused Location Provider. */
class LocationRepository(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    /** Última ubicación obtenida (la usan los workers en segundo plano). */
    @Volatile
    var lastKnown: GeoPoint? = null
        private set

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Devuelve la ubicación actual o null si no hay permiso / GPS apagado. */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): GeoPoint? {
        if (!hasPermission()) return null
        return try {
            val location = fusedClient
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
                .await()
                ?: fusedClient.lastLocation.await()
            location?.let { GeoPoint(it.latitude, it.longitude) }?.also { lastKnown = it }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        /** Ubicación por defecto (la del prototipo) cuando no hay GPS disponible. */
        val DEFAULT = GeoPoint(19.4326, -99.1332)
    }
}
