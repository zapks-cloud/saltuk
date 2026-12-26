package com.zapks.saltuk

import com.zapks.saltuk.domain.Qibla
import org.junit.Assert.assertEquals
import org.junit.Test

/** اتجاه القبلة من مدن مرجعية، بمقارنة قيم محسوبة مستقلة. */
class QiblaTest {

    private fun check(lat: Double, lon: Double, expected: Double) {
        assertEquals(expected, Qibla.bearing(lat, lon), 0.3)
    }

    @Test fun cairo() = check(30.0444, 31.2357, 136.14)
    @Test fun casablanca() = check(33.5731, -7.5898, 93.68)
    @Test fun london() = check(51.5074, -0.1278, 118.99)
    @Test fun jakarta() = check(-6.2088, 106.8456, 295.15)

    @Test fun bearingIsAlwaysInRange() {
        for (lat in -80..80 step 20) for (lon in -180..180 step 30) {
            val b = Qibla.bearing(lat.toDouble(), lon.toDouble())
            assert(b >= 0.0 && b < 360.0) { "bearing out of range at $lat,$lon: $b" }
        }
    }

    @Test fun declinationShiftsTheMagneticBearing() {
        assertEquals(130.0, Qibla.magneticBearing(136.0, 6.0), 0.001)
        assertEquals(356.0, Qibla.magneticBearing(2.0, 6.0), 0.001)
    }

    @Test fun angleDeltaWrapsAroundNorth() {
        assertEquals(10.0, Qibla.angleDelta(355.0, 5.0), 0.001)
        assertEquals(180.0, Qibla.angleDelta(0.0, 180.0), 0.001)
    }
}
