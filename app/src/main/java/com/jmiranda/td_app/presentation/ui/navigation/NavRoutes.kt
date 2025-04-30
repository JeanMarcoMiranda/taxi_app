package com.jmiranda.td_app.presentation.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppDestination {
    // Devuelve la ruta generada por Navigation Compose (nombre completo de la clase)
    fun route(): String = this::class.qualifiedName ?: this.toString()
}

// Login screen (no arguments)
@Serializable
object Onboarding : AppDestination

// Login screen (no arguments)
@Serializable
object Login : AppDestination

// Dashboard screen (no arguments)
@Serializable
object Dashboard : AppDestination

// History screen (no arguments)
@Serializable
object History : AppDestination

fun AppDestination.isAuthRoute(): Boolean {
    return this is Login
}