package com.jmiranda.td_app.core.util

import android.content.Context
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.*
import java.util.concurrent.TimeUnit

/**
 * Helper para obtener actualizaciones de ubicación usando FusedLocationProvider
 * Simplificado para mejor legibilidad y mantenimiento
 */
class LocationHelper(private val context: Context) {

    companion object {
        private const val TAG = "LocationHelper"
        private const val UPDATE_INTERVAL_SECONDS = 5L
        private const val MIN_UPDATE_INTERVAL_SECONDS = 2L
        private const val MAX_UPDATE_DELAY_SECONDS = 10L
    }

    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    private var locationCallback: LocationCallback? = null

    private val locationRequest: LocationRequest by lazy {
        LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            TimeUnit.SECONDS.toMillis(UPDATE_INTERVAL_SECONDS)
        )
            .setMinUpdateIntervalMillis(TimeUnit.SECONDS.toMillis(MIN_UPDATE_INTERVAL_SECONDS))
            .setMaxUpdateDelayMillis(TimeUnit.SECONDS.toMillis(MAX_UPDATE_DELAY_SECONDS))
            .build()
    }

    /**
     * Inicia las actualizaciones de ubicación
     * @param onLocationUpdate Callback ejecutado cuando se recibe una nueva ubicación
     * @throws SecurityException Si no se tienen permisos de ubicación
     */
    fun startLocationUpdates(onLocationUpdate: (Double, Double) -> Unit) {
        stopLocationUpdates() // Prevenir múltiples callbacks

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.locations.forEach { location ->
                    Log.d(TAG, "Nueva ubicación: lat=${location.latitude}, lon=${location.longitude}, accuracy=${location.accuracy}m")
                    onLocationUpdate(location.latitude, location.longitude)
                }
            }

            override fun onLocationAvailability(locationAvailability: LocationAvailability) {
                Log.d(TAG, "Disponibilidad de ubicación: ${locationAvailability.isLocationAvailable}")
                if (!locationAvailability.isLocationAvailable) {
                    Log.w(TAG, "Ubicación no disponible. Verifica GPS o conexión de red.")
                }
            }
        }

        try {
            // Solicitar actualizaciones
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback!!,
                Looper.getMainLooper()
            )

            // Obtener última ubicación conocida para envío inmediato
            getLastKnownLocation(onLocationUpdate)

            Log.d(TAG, "Actualizaciones de ubicación iniciadas (intervalo: ${UPDATE_INTERVAL_SECONDS}s)")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permisos de ubicación no concedidos: ${e.message}")
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al iniciar actualizaciones de ubicación: ${e.message}")
        }
    }

    /**
     * Detiene las actualizaciones de ubicación
     */
    fun stopLocationUpdates() {
        locationCallback?.let { callback ->
            fusedLocationClient.removeLocationUpdates(callback)
            Log.d(TAG, "Actualizaciones de ubicación detenidas")
        }
        locationCallback = null
    }

    private fun getLastKnownLocation(onLocationUpdate: (Double, Double) -> Unit) {
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    location?.let {
                        Log.d(TAG, "Última ubicación conocida: lat=${it.latitude}, lon=${it.longitude}, accuracy=${it.accuracy}m")
                        onLocationUpdate(it.latitude, it.longitude)
                    } ?: Log.w(TAG, "No se encontró última ubicación conocida")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error al obtener última ubicación: ${e.message}")
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "Sin permisos para obtener última ubicación: ${e.message}")
        }
    }
}