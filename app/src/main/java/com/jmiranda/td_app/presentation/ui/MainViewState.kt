package com.jmiranda.td_app.presentation.ui

import com.jmiranda.td_app.domain.model.User

/**
 * Estado de la UI principal de la aplicación
 * Contiene solo los datos necesarios para el manejo de ubicación y estado del usuario
 */
data class MainViewState(
    val user: User? = null,
    val isTrackingLocation: Boolean = false,
    val lastKnownLatitude: Double? = null,
    val lastKnownLongitude: Double? = null,
    val previousLatitude: Double? = null,
    val previousLongitude: Double? = null,
    val locationUpdateTimestamp: Long = 0,
    val errorMessage: String? = null
)