package mx.edu.utez.parkalert.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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

    /**
     * Ubicación en tiempo real: emite un punto nuevo cada vez que el usuario se mueve.
     * Las actualizaciones se detienen al cancelar la recolección del Flow.
     */
    @SuppressLint("MissingPermission")
    fun locationUpdates(): Flow<GeoPoint> = callbackFlow {
        if (!hasPermission()) {
            close()
            return@callbackFlow
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MS)
            .setMinUpdateIntervalMillis(FASTEST_INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_DISTANCE_METERS)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let {
                    val point = GeoPoint(it.latitude, it.longitude)
                    lastKnown = point
                    trySend(point)
                }
            }
        }
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (e: Exception) {
            close(e)
            return@callbackFlow
        }
        awaitClose { fusedClient.removeLocationUpdates(callback) }
    }

    companion object {
        private const val UPDATE_INTERVAL_MS = 4_000L
        private const val FASTEST_INTERVAL_MS = 2_000L
        private const val MIN_DISTANCE_METERS = 5f

        /** Distancia en metros entre dos puntos. */
        fun distanceMeters(a: GeoPoint, b: GeoPoint): Float {
            val result = FloatArray(1)
            Location.distanceBetween(a.lat, a.lng, b.lat, b.lng, result)
            return result[0]
        }

        /** Ubicación por defecto (la del prototipo) cuando no hay GPS disponible. */
        val DEFAULT = GeoPoint(19.4326, -99.1332)
    }
}
