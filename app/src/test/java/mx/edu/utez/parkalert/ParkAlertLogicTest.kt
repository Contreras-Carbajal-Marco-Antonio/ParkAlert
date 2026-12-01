package mx.edu.utez.parkalert

import mx.edu.utez.parkalert.data.local.entity.BillingType
import mx.edu.utez.parkalert.data.repository.roundCoordinate
import mx.edu.utez.parkalert.ui.components.WalkingPatternDetector
import mx.edu.utez.parkalert.ui.components.formatBilling
import mx.edu.utez.parkalert.ui.components.formatDistance
import mx.edu.utez.parkalert.ui.components.formatShortPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkAlertLogicTest {

    @Test
    fun formatBilling_matchesPrototypeLabels() {
        assertEquals("\$25 MXN / hora", formatBilling(BillingType.POR_HORA, 25.0))
        assertEquals("\$60 MXN (Tiempo libre)", formatBilling(BillingType.TIEMPO_LIBRE, 60.0))
        assertEquals("Gratis (Vía pública)", formatBilling(BillingType.GRATIS, 0.0))
        assertEquals("\$25/h", formatShortPrice(BillingType.POR_HORA, 25.0))
        assertEquals("\$12.50/h", formatShortPrice(BillingType.POR_HORA, 12.5))
    }

    @Test
    fun formatDistance_usesMetersAndKilometers() {
        assertEquals("140 m", formatDistance(140.0))
        assertEquals("1.2 km", formatDistance(1234.0))
    }

    @Test
    fun roundCoordinate_keepsSixDecimals() {
        assertEquals(19.432612, 19.43261234567891.roundCoordinate(), 0.0)
        assertEquals(-99.133201, (-99.13320149).roundCoordinate(), 0.0)
    }

    @Test
    fun walkingDetector_triggersOnRepeatedSteps() {
        var triggered = 0
        val detector = WalkingPatternDetector { triggered++ }
        var t = 0L
        // Teléfono quieto (solo gravedad)
        repeat(50) { detector.onSample(0f, 0f, 9.81f, t); t += 20_000_000 }
        assertEquals(0, triggered)
        // Pasos: picos de aceleración cada ~0.5 s
        repeat(8) {
            repeat(5) { detector.onSample(0f, 0f, 9.81f, t); t += 20_000_000 }
            detector.onSample(0f, 0f, 14.5f, t); t += 20_000_000
            repeat(20) { detector.onSample(0f, 0f, 9.81f, t); t += 20_000_000 }
        }
        assertTrue(triggered >= 1)
    }

    @Test
    fun walkingDetector_ignoresStillPhone() {
        var triggered = false
        val detector = WalkingPatternDetector { triggered = true }
        var t = 0L
        repeat(500) { detector.onSample(0.05f, -0.03f, 9.8f, t); t += 20_000_000 }
        assertFalse(triggered)
    }
}
