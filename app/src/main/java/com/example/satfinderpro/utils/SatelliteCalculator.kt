package com.example.satfinderpro.utils

import android.content.Context
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.math.sqrt

class SatelliteCalculator(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)

    data class AlignmentData(
        val azimuth: Double,
        val elevation: Double,
        val polarization: Double,
        val latitude: Double,
        val longitude: Double,
        val altitude: Double
    )

    fun getCurrentLocation(callback: (Location?) -> Unit) {
        try {
            val cancellationToken = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY,
                cancellationToken.token
            ).addOnSuccessListener { location ->
                callback(location)
            }.addOnFailureListener {
                callback(null)
            }
        } catch (e: SecurityException) {
            callback(null)
        }
    }

    companion object {
        fun calculateAlignment(
            userLat: Double,
            userLon: Double,
            userAlt: Double = 0.0,
            satelliteLon: Double
        ): AlignmentData {
            // Convert to radians
            val latRad = Math.toRadians(userLat)
            val lonRad = Math.toRadians(userLon)
            val satLonRad = Math.toRadians(satelliteLon)

            // Calculate delta longitude
            val deltaLon = satLonRad - lonRad

            // Calculate azimuth using spherical trigonometry
            val y = sin(deltaLon)
            val x = cos(latRad) * tan(Math.toRadians(satelliteLon)) - sin(latRad) * cos(deltaLon)

            var azimuth = Math.toDegrees(atan2(y, x))
            if (azimuth < 0) azimuth += 360.0

            // Calculate elevation
            // Earth radius in km
            val earthRadius = 6371.0
            // Geostationary orbit altitude in km
            val geoOrbitRadius = 42164.0

            val cosDeltaLon = cos(deltaLon)
            val centralAngle = acos(cos(latRad) * cosDeltaLon)

            val distance = sqrt(
                earthRadius * earthRadius + geoOrbitRadius * geoOrbitRadius -
                        2 * earthRadius * geoOrbitRadius * cos(centralAngle)
            )

            val elevation = Math.toDegrees(
                acos((geoOrbitRadius / distance) * sin(centralAngle))
            )

            // Calculate polarization/skew angle
            val skew = Math.toDegrees(atan2(sin(deltaLon), tan(latRad)))

            return AlignmentData(
                azimuth = azimuth,
                elevation = elevation,
                polarization = skew,
                latitude = userLat,
                longitude = userLon,
                altitude = userAlt
            )
        }

        private fun acos(x: Double): Double = kotlin.math.acos(x.coerceIn(-1.0, 1.0))
    }
}
