package com.jmiranda.td_app.presentation.ui

import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.ConnectionState

data class MainViewState(
    val user: User? = null,
    val isLoggedIn: Boolean = false,
    val authToken: String? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val isTrackingLocation: Boolean = false,
    val lastKnownLatitude: Double? = null,
    val lastKnownLongitude: Double? = null,
    val locationUpdateTimestamp: Long = 0,
    val errorMessage: String? = null,
    val previousPresenceStatus: String? = null // New field to track previous status
)