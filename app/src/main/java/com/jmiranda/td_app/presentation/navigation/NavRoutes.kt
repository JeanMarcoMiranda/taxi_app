package com.jmiranda.td_app.presentation.navigation

import kotlinx.serialization.Serializable

// Login screen (no arguments)
@Serializable
object Login

// Dashboard screen (no arguments)
@Serializable
object Dashboard

// Service screen (requires service details)
@Serializable
data class Service(
    val serviceId: String,
    val clientName: String,
    val pickupAddress: String
)

// History screen (no arguments)
@Serializable
object History