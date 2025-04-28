package com.jmiranda.td_app.presentation.ui.navigation

// presentation/navigation/NavGraph.kt
object NavGraph {
    // Lista de rutas donde se muestra el drawer
    val drawerRoutes = listOf(
        Dashboard,
        History
    )

    // Verifica si la ruta actual debe mostrar el drawer
    fun shouldShowDrawer(route: AppDestination?): Boolean {
        return route in drawerRoutes
    }
}