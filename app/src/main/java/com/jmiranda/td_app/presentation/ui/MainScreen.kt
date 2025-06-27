package com.jmiranda.td_app.presentation.ui

import android.util.Log
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
fun MainScreen(
    // No necesitas pasar navController si lo creas aquí
    mainViewModel: MainViewModel = koinViewModel() // Obtener el ViewModel
) {
    val navController = rememberNavController()
    val navigationManager = remember { NavigationManager(navController) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current

    // Obtener el estado de la UI
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

    // Observar el usuario actual, estado de login y token para compatibilidad con código existente
    val currentUser by mainViewModel.currentUser.collectAsState()
    val isLoggedIn by mainViewModel.isLoggedIn.collectAsState()
    val authToken by mainViewModel.authToken.collectAsState()

    // Obtener la ruta actual
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    // Creamos una instancia del helper de ubicación
    val locationHelper = remember { LocationHelper(context) }

    // Verificar permisos de ubicación
    val permissionState = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    LaunchedEffect(permissionState.status) {
        if (permissionState.status is PermissionStatus.Denied) {
            Log.w("MainScreen", "Permiso de ubicación denegado")
            Toast.makeText(
                context,
                "El permiso de ubicación es necesario para la aplicación",
                Toast.LENGTH_LONG
            ).show()
        } else if (permissionState.status is PermissionStatus.Granted) {
            Log.d("MainScreen", "Permiso de ubicación concedido")
        }
    }

    LaunchedEffect(permissionState) {
        if (!permissionState.status.isGranted) {
            permissionState.launchPermissionRequest()
        }
    }

    // Controlar actualizaciones de ubicación según presence_status
    LaunchedEffect(uiState.user?.presence_status, currentRoute) {
        Log.d("MainScreen", "presence_status: ${uiState.user?.presence_status}, currentRoute: $currentRoute")
        val isOnValidRoute = currentRoute == Dashboard::class.qualifiedName || currentRoute == History::class.qualifiedName
        if (uiState.user?.presence_status == "online" && permissionState.status.isGranted && isOnValidRoute) {
            Log.d("MainScreen", "Usuario online, permisos concedidos y en ruta válida, iniciando actualizaciones de ubicación")
            try {
                locationHelper.startLocationUpdates { latitude, longitude ->
                    Log.d("MainScreen", "Ubicación recibida: lat=$latitude, lon=$longitude")
                    mainViewModel.processIntent(
                        MainIntent.UpdateUserLocation(
                            latitude,
                            longitude
                        )
                    )
                }
            } catch (e: SecurityException) {
                Log.e("MainScreen", "Error: Permisos de ubicación no concedidos: ${e.message}")
                Toast.makeText(context, "Permisos de ubicación requeridos", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Log.e("MainScreen", "Error al iniciar actualizaciones: ${e.message}")
            }
        } else {
            Log.d("MainScreen", "Usuario offline, user null, permisos no concedidos o ruta no válida, deteniendo actualizaciones")
            locationHelper.stopLocationUpdates()
        }
    }

    // Detener actualizaciones al salir del composable
    DisposableEffect(Unit) {
        onDispose {
            Log.d("MainScreen", "DisposableEffect: Deteniendo actualizaciones de ubicación al salir")
            locationHelper.stopLocationUpdates()
        }
    }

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

    // Proporcionar el drawerState y navigationManager a toda la aplicación
    CompositionLocalProvider(
        LocalDrawerState provides drawerState,
        LocalNavigationManager provides navigationManager,
        LocalCurrentUser provides currentUser,
        LocalIsLoggedIn provides isLoggedIn,
        LocalAuthToken provides authToken
    ) {
        AppDrawer(navigationManager = navigationManager, onLogout = {
            mainViewModel.logout()
            navController.navigate(Onboarding)
        }) {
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

val LocalCurrentUser = compositionLocalOf<User?> {
    error("CurrentUser no proporcionado")
}

val LocalIsLoggedIn = compositionLocalOf<Boolean> {
    error("IsLoggedIn no proporcionado")
}

val LocalAuthToken = compositionLocalOf<String?> {
    error("AuthToken no proporcionado")
}