package com.jmiranda.td_app.presentation.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.navigation.compose.rememberNavController
import com.jmiranda.td_app.presentation.ui.common.drawer.AppDrawer
import com.jmiranda.td_app.presentation.ui.navigation.AppNavHost
import com.jmiranda.td_app.presentation.ui.navigation.NavigationManager

import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    // No necesitas pasar navController si lo creas aquí
    mainViewModel: MainViewModel = koinViewModel() // Obtener el ViewModel
) {
    val navController = rememberNavController()
    val navigationManager = remember { NavigationManager(navController) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Proporcionar el drawerState y navigationManager a toda la aplicación
    CompositionLocalProvider(
        LocalDrawerState provides drawerState,
        LocalNavigationManager provides navigationManager
    ) {
        AppDrawer(navigationManager = navigationManager) {
            AppNavHost(navController = navController)
        }
    }
}

// Definimos CompositionLocal para acceder al DrawerState desde cualquier composable
val LocalDrawerState = compositionLocalOf<DrawerState> {
    error("DrawerState no proporcionado")
}

// Definimos CompositionLocal para acceder al NavigationManager desde cualquier composable
val LocalNavigationManager = compositionLocalOf<NavigationManager> {
    error("NavigationManager no proporcionado")
}