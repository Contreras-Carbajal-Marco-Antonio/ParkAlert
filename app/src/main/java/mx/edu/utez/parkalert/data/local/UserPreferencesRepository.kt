package mx.edu.utez.parkalert.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "parkalert_session")

object UserRole {
    const val CLIENTE = "cliente"
    const val ADMIN = "admin"
}

/** Sesión del usuario guardada localmente después del login. */
data class UserSession(
    val isLoggedIn: Boolean = false,
    val userId: Long = 0,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "",
    val carModel: String = "",
    val carPlate: String = "",
    val businessName: String = ""
) {
    val isClient: Boolean get() = role == UserRole.CLIENTE
    val isAdmin: Boolean get() = role == UserRole.ADMIN
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_ID = longPreferencesKey("user_id")
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val ROLE = stringPreferencesKey("role")
        val CAR_MODEL = stringPreferencesKey("car_model")
        val CAR_PLATE = stringPreferencesKey("car_plate")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val KNOWN_RESERVATIONS = stringSetPreferencesKey("known_reservation_ids")
        val NOTIFIED_NEARBY = stringSetPreferencesKey("notified_nearby_ids")
        val LAST_LAT = doublePreferencesKey("last_lat")
        val LAST_LNG = doublePreferencesKey("last_lng")
    }

    val session: Flow<UserSession> = context.dataStore.data.map { prefs ->
        val userId = prefs[Keys.USER_ID] ?: 0L
        UserSession(
            isLoggedIn = userId > 0,
            userId = userId,
            name = prefs[Keys.NAME].orEmpty(),
            email = prefs[Keys.EMAIL].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            role = prefs[Keys.ROLE].orEmpty(),
            carModel = prefs[Keys.CAR_MODEL].orEmpty(),
            carPlate = prefs[Keys.CAR_PLATE].orEmpty(),
            businessName = prefs[Keys.BUSINESS_NAME].orEmpty()
        )
    }

    suspend fun currentSession(): UserSession = session.first()

    suspend fun saveSession(session: UserSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.NAME] = session.name
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.PHONE] = session.phone
            prefs[Keys.ROLE] = session.role
            prefs[Keys.CAR_MODEL] = session.carModel
            prefs[Keys.CAR_PLATE] = session.carPlate
            prefs[Keys.BUSINESS_NAME] = session.businessName
        }
    }

    suspend fun updateProfile(
        name: String,
        phone: String,
        carModel: String,
        carPlate: String,
        businessName: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NAME] = name
            prefs[Keys.PHONE] = phone
            prefs[Keys.CAR_MODEL] = carModel
            prefs[Keys.CAR_PLATE] = carPlate
            prefs[Keys.BUSINESS_NAME] = businessName
        }
    }

    /** Reservas que el anfitrión ya conoce (para notificar solo las nuevas). */
    suspend fun knownReservationIds(): Set<String> =
        context.dataStore.data.first()[Keys.KNOWN_RESERVATIONS] ?: emptySet()

    suspend fun saveKnownReservationIds(ids: Set<String>) {
        context.dataStore.edit { prefs -> prefs[Keys.KNOWN_RESERVATIONS] = ids }
    }

    /** Lugares cercanos de los que ya se avisó al cliente (para no repetir la notificación). */
    suspend fun notifiedNearbyIds(): Set<String> =
        context.dataStore.data.first()[Keys.NOTIFIED_NEARBY] ?: emptySet()

    suspend fun saveNotifiedNearbyIds(ids: Set<String>) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFIED_NEARBY] = ids }
    }

    /** Última ubicación conocida del cliente (la usa la revisión en segundo plano). */
    suspend fun lastLocation(): Pair<Double, Double>? {
        val prefs = context.dataStore.data.first()
        val lat = prefs[Keys.LAST_LAT] ?: return null
        val lng = prefs[Keys.LAST_LNG] ?: return null
        return lat to lng
    }

    suspend fun saveLastLocation(lat: Double, lng: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_LAT] = lat
            prefs[Keys.LAST_LNG] = lng
        }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}
