package com.jmiranda.td_app.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface AppDestination

// Login screen (no arguments)
@Serializable
object Onboarding: AppDestination

// Login screen (no arguments)
@Serializable
object Login: AppDestination

// Dashboard screen (no arguments)
@Serializable
object Dashboard: AppDestination

// Service screen (requires service details)
@Serializable
data class Service(
    val serviceId: String,
    val clientName: String,
    val pickupAddress: String
) : AppDestination

// History screen (no arguments)
@Serializable
object History : AppDestination