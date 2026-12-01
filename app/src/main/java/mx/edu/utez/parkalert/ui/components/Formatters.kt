package mx.edu.utez.parkalert.ui.components

import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.data.local.entity.Parking
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.roundToInt

fun formatPrice(price: Double): String =
    if (price % 1.0 == 0.0) price.toInt().toString() else String.format(Locale.US, "%.2f", price)

/** "$25 MXN / hora", "$60 MXN (Tiempo libre)" o "Gratis (Vía pública)". */
fun formatBilling(billingType: String, price: Double): String = when {
    billingType == BillingType.GRATIS || price == 0.0 -> "Gratis (Vía pública)"
    billingType == BillingType.POR_HORA -> "\$${formatPrice(price)} MXN / hora"
    else -> "\$${formatPrice(price)} MXN (Tiempo libre)"
}

/** Versión corta para los marcadores del mapa: "Gratis", "$25/h", "$60 libre". */
fun formatShortPrice(billingType: String, price: Double): String = when {
    billingType == BillingType.GRATIS || price == 0.0 -> "Gratis"
    billingType == BillingType.POR_HORA -> "\$${formatPrice(price)}/h"
    else -> "\$${formatPrice(price)} libre"
}

fun formatDistance(meters: Double?): String = when {
    meters == null -> "Distancia no disponible"
    meters < 1000 -> "${meters.roundToInt()} m"
    else -> String.format(Locale.US, "%.1f km", meters / 1000)
}

/** Minutos aproximados en auto (≈20 km/h en zona urbana). */
fun estimateDriveMinutes(meters: Double?): Int =
    if (meters == null) 0 else (meters / 333.0).roundToInt().coerceAtLeast(1)

/** "Justo ahora", "Hace 5 min", "Hace 2 h"... a partir de una fecha ISO-8601 (UTC). */
fun formatRelativeTime(isoDate: String?): String {
    val instant = try {
        isoDate?.let { Instant.parse(it) }
    } catch (_: Exception) {
        null
    } ?: return ""
    val minutes = Duration.between(instant, Instant.now()).toMinutes()
    return when {
        minutes < 1 -> "Justo ahora"
        minutes < 60 -> "Hace $minutes min"
        minutes < 60 * 24 -> "Hace ${minutes / 60} h"
        else -> "Hace ${minutes / (60 * 24)} días"
    }
}

/** Para lugares en calle se muestra "Libre ahora" / "En 3 min"; para cocheras, la última actualización. */
fun Parking.freshnessLabel(): String =
    availabilityLabel?.takeIf { isStreet && it.isNotBlank() } ?: formatRelativeTime(updatedAt)
