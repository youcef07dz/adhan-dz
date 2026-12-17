package com.example.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Qibla direction from any coordinate to the Kaaba in Mecca. */
object QiblaCalculator {
  // Kaaba coordinates (verified: 21.422487°N, 39.826206°E).
  const val KAABA_LAT = 21.422487
  const val KAABA_LON = 39.826206

  /** Approximate magnetic declination for Algeria in degrees (east positive). */
  const val ALGERIA_DECLINATION_DEG = 0.8f

  /** Clockwise degrees from true north to the Kaaba. */
  fun bearingDegrees(lat: Double, lon: Double): Double {
    val phi1 = Math.toRadians(lat)
    val phi2 = Math.toRadians(KAABA_LAT)
    val deltaLon = Math.toRadians(KAABA_LON - lon)
    val y = sin(deltaLon) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLon)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
  }

  /** Great-circle distance in km to the Kaaba. */
  fun distanceKm(lat: Double, lon: Double): Double {
    val r = 6371.0
    val phi1 = Math.toRadians(lat)
    val phi2 = Math.toRadians(KAABA_LAT)
    val dPhi = phi2 - phi1
    val dLon = Math.toRadians(KAABA_LON - lon)
    val a = sin(dPhi / 2) * sin(dPhi / 2) + cos(phi1) * cos(phi2) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
  }
}
