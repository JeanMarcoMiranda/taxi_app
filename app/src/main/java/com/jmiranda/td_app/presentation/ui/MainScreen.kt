package com.jmiranda.td_app.presentation.ui

import android.util.Log
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jmiranda.td_app.core.util.LocationHelper
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.presentation.ui.common.drawer.AppDrawer
import com.jmiranda.td_app.presentation.ui.navigation.AppNavHost
import com.jmiranda.td_app.presentation.ui.navigation.NavigationManager
import com.jmiranda.td_app.presentation.ui.navigation.Onboarding
import com.google.accompanist.permissions.*
import com.jmiranda.td_app.presentation.ui.navigation.Dashboard
import com.jmiranda.td_app.presentation.ui.navigation.History

import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MainScreen(mainViewModel: MainViewModel = koinViewModel()) {
    val navController = rememberNavController()
    val navigationManager = remember { NavigationManager(navController) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current

    // Estados principales
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val currentUser by mainViewModel.currentUser.collectAsState()
    val isLoggedIn by mainViewModel.isLoggedIn.collectAsState()
    val authToken by mainViewModel.authToken.collectAsState()

    // Navegación
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    // Helper de ubicación
    val locationHelper = remember { LocationHelper(context) }

    // Permisos de ubicación
    val permissionState = rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    // Solicitar permisos al inicio
    LaunchedEffect(Unit) {
        if (!permissionState.status.isGranted) {
            permissionState.launchPermissionRequest()
        }
    }

    // Manejo de permisos denegados
    LaunchedEffect(permissionState.status) {
        when (permissionState.status) {
            is PermissionStatus.Denied -> {
                Log.w("MainScreen", "Permiso de ubicación denegado")
                Toast.makeText(
                    context,
                    "El permiso de ubicación es necesario para la aplicación",
                    Toast.LENGTH_LONG
                ).show()
            }
            is PermissionStatus.Granted -> {
                Log.d("MainScreen", "Permiso de ubicación concedido")
            }
        }
    }

    // Control de actualizaciones de ubicación
    LaunchedEffect(uiState.user?.presence_status, currentRoute, permissionState.status) {
        val isUserOnline = uiState.user?.presence_status == "online"
        val hasPermissions = permissionState.status.isGranted
        val isOnValidRoute = currentRoute in listOf(
            Dashboard::class.qualifiedName,
            History::class.qualifiedName
        )

        Log.d("MainScreen", "Estado: online=$isUserOnline, permisos=$hasPermissions, ruta válida=$isOnValidRoute")

        if (isUserOnline && hasPermissions) {
            Log.d("MainScreen", "Iniciando actualizaciones de ubicación")
            try {
                locationHelper.startLocationUpdates { latitude, longitude ->
                    Log.d("MainScreen", "Ubicación recibida: lat=$latitude, lon=$longitude")
                    mainViewModel.processIntent(MainIntent.UpdateUserLocation(latitude, longitude))
                }
            } catch (e: SecurityException) {
                Log.e("MainScreen", "Error de permisos: ${e.message}")
                Toast.makeText(context, "Permisos de ubicación requeridos", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Log.e("MainScreen", "Error al iniciar actualizaciones: ${e.message}")
            }
        } else {
            Log.d("MainScreen", "Deteniendo actualizaciones de ubicación")
            locationHelper.stopLocationUpdates()
        }
    }

    // Limpiar recursos al salir
    DisposableEffect(Unit) {
        onDispose {
            Log.d("MainScreen", "Limpiando recursos de ubicación")
            locationHelper.stopLocationUpdates()
        }
    }

    // Manejo de efectos (Toast, errores)
    LaunchedEffect(mainViewModel) {
        mainViewModel.effect.collect { effect ->
            when (effect) {
                is MainEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is MainEffect.ShowError -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // UI Principal
    CompositionLocalProvider(
        LocalDrawerState provides drawerState,
        LocalNavigationManager provides navigationManager,
        LocalCurrentUser provides currentUser,
        LocalIsLoggedIn provides isLoggedIn,
        LocalAuthToken provides authToken
    ) {
        AppDrawer(
            navigationManager = navigationManager,
            onLogout = {
                mainViewModel.logout()
                navController.navigate(Onboarding)
            }
        ) {
            AppNavHost(navController = navController)
        }
    }
}

// CompositionLocal providers
val LocalDrawerState = compositionLocalOf<DrawerState> {
    error("DrawerState no proporcionado")
}
val LocalNavigationManager = compositionLocalOf<NavigationManager> {
    error("NavigationManager no proporcionado")
}
val LocalCurrentUser = compositionLocalOf<User?> {
    error("CurrentUser no proporcionado")
}
val LocalIsLoggedIn = compositionLocalOf<Boolean> {
    error("IsLoggedIn no proporcionado")
}
val LocalAuthToken = compositionLocalOf<String?> {
    error("AuthToken no proporcionado")
}