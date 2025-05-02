package com.jmiranda.td_app.core.util

import android.content.Context
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.*
import java.util.concurrent.TimeUnit

/**
 * Clase auxiliar para obtener actualizaciones de ubicación del dispositivo.
 * Utiliza la API de FusedLocationProvider de Google Play Services.
 */
class LocationHelper(private val context: Context) {

    private val TAG = "LocationHelper"

    // Cliente para el servicio de ubicación
    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    // Callback para recibir las actualizaciones de ubicación
    private var locationCallback: LocationCallback? = null

    // Configuración de la solicitud de ubicación
    private val locationRequest: LocationRequest by lazy {
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, TimeUnit.SECONDS.toMillis(5))
            .setMinUpdateIntervalMillis(TimeUnit.SECONDS.toMillis(2)) // Intervalo más rápido
            .setMaxUpdateDelayMillis(TimeUnit.SECONDS.toMillis(10)) // Retraso máximo para actualizaciones agrupadas
            .build()
    }

    /**
     * Inicia las actualizaciones de ubicación.
     *
     * @param onLocationUpdate Callback que se ejecutará cuando se reciba una nueva ubicación.
     * @throws SecurityException Si no se tienen los permisos necesarios.
     */
    fun startLocationUpdates(onLocationUpdate: (Double, Double) -> Unit) {
        // Detener cualquier actualización previa para evitar duplicados
        stopLocationUpdates()

        // Crear un nuevo callback
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                val locations = locationResult.locations
                if (locations.isEmpty()) {
                    Log.w(TAG, "onLocationResult: No se recibieron ubicaciones")
                    return
                }
                for (location in locations) {
                    Log.d(TAG, "Nueva ubicación: lat=${location.latitude}, lon=${location.longitude}, " +
                            "accuracy=${location.accuracy}, time=${location.time}")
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
            // Solicitar actualizaciones de ubicación
            Log.d(TAG, "Solicitando actualizaciones de ubicación con interval=${locationRequest.interval}")
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback!!,
                Looper.getMainLooper()
            )

            // Obtener la última ubicación conocida
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        Log.d(TAG, "Última ubicación conocida: lat=${location.latitude}, " +
                                "lon=${location.longitude}, accuracy=${location.accuracy}")
                        onLocationUpdate(location.latitude, location.longitude)
                    } else {
                        Log.w(TAG, "No se encontró última ubicación conocida")
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error al obtener última ubicación conocida: ${e.message}")
                }

            Log.d(TAG, "Actualizaciones de ubicación iniciadas correctamente")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permisos de ubicación no concedidos: ${e.message}")
            throw e // Propagar la excepción para que el llamador la maneje
        } catch (e: Exception) {
            Log.e(TAG, "Error al iniciar actualizaciones de ubicación: ${e.message}")
        }
    }

    /**
     * Detiene las actualizaciones de ubicación.
     */
    fun stopLocationUpdates() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            Log.d(TAG, "Actualizaciones de ubicación detenidas")
        }
        locationCallback = null
    }
}