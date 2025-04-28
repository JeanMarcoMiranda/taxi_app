package com.jmiranda.td_app.presentation.ui.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

private const val TAG = "NavigationManager"

// Clase que gestiona la navegación en la aplicación
class NavigationManager(val navController: NavHostController) {

    // Navega a un destino específico
    fun navigateTo(destination: AppDestination) {
        try {
            navController.navigate(destination) {
                launchSingleTop = true
                Log.d(TAG, "Navigation options - launchSingleTop: $launchSingleTop")

                if (destination == Dashboard) {
                    val popUpRoute = Json.encodeToString(serializer<AppDestination>(), Dashboard)
                    Log.d(TAG, "Popping back stack to Dashboard, popUpRoute: $popUpRoute")
                    popUpTo(popUpRoute) {
                        inclusive = false
                        Log.d(TAG, "PopUpTo configured - inclusive: $inclusive")
                    }
                }
            }
            Log.i(TAG, "Navigation successful to: $destination")
        } catch (e: Exception) {
            Log.e(TAG, "Error during navigation to $destination: ${e.message}", e)
        }
    }

    // Obtiene la ruta actual como AppDestination
    @Composable
    fun currentRoute(): AppDestination? {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val route = navBackStackEntry?.destination?.route
        Log.d(TAG, "Current back stack entry route: $route")

        if (route == null) {
            Log.w(TAG, "No route found in current back stack entry")
            return null
        }

        return when (route) {
            "com.jmiranda.td_app.presentation.ui.navigation.Onboarding" -> Onboarding
            "com.jmiranda.td_app.presentation.ui.navigation.Login" -> Login
            "com.jmiranda.td_app.presentation.ui.navigation.Dashboard" -> Dashboard
            "com.jmiranda.td_app.presentation.ui.navigation.History" -> History
            else -> {
                null
            }
        }

//        return try {
//            val decodedDestination = Json.decodeFromString(serializer<AppDestination>(), route)
//            Log.d(TAG, "Successfully decoded route to destination: $decodedDestination")
//            decodedDestination
//        } catch (e: Exception) {
//            Log.e(TAG, "Error decoding route: $route, error: ${e.message}", e)
//            null
//        }
    }

    // Determina si se debe mostrar el drawer basado en la ruta actual
    @Composable
    fun shouldShowDrawer(): Boolean {
        val currentRoute = currentRoute()
        Log.d(TAG, "Checking shouldShowDrawer for route: $currentRoute")
        val shouldShow = NavGraph.shouldShowDrawer(currentRoute)
        Log.d(TAG, "shouldShowDrawer result: $shouldShow")
        return shouldShow
    }
}