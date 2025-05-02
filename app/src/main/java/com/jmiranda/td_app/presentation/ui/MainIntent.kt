package com.jmiranda.td_app.presentation.ui

sealed class MainIntent {
    object StartLocationUpdates : MainIntent()
    object StopLocationUpdates : MainIntent()

    object SendLocationUpdate : MainIntent()
    data class UpdateUserLocation(val latitude: Double, val longitude: Double) : MainIntent()
    object SendPing : MainIntent()
}