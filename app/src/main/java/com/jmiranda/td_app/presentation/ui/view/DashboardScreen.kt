package com.jmiranda.td_app.presentation.ui.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Creamos un Sealed Class para representar las opciones del Drawer
sealed class DrawerScreen(val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String) {
    object Dashboard : DrawerScreen("dashboard", Icons.Default.Home, "Dashboard")
    object History : DrawerScreen("history", Icons.Default.History, "History")
}

// Creamos un Enum para representar las opciones del FAB contextual menu
enum class FabMenuOption {
    GoOnline,
    GoOffline
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    isOnline: Boolean, // Estado que le pasamos a la pantalla
    onFabOptionSelected: (FabMenuOption) -> Unit, // Callback para manejar la selección del FAB menú
    onDrawerItemClicked: (DrawerScreen) -> Unit // Callback para manejar la selección del Drawer
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var fabMenuExpanded by remember { mutableStateOf(false) } // Estado para controlar la visibilidad del FAB menú

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                // Opción Dashboard
                NavigationDrawerItem(
                    icon = { Icon(DrawerScreen.Dashboard.icon, contentDescription = null) },
                    label = { Text(DrawerScreen.Dashboard.title) },
                    selected = true, // Puedes manejar el estado seleccionado si estás en esta pantalla
                    onClick = {
                        scope.launch { drawerState.close() }
                        onDrawerItemClicked(DrawerScreen.Dashboard)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                // Opción History
                NavigationDrawerItem(
                    icon = { Icon(DrawerScreen.History.icon, contentDescription = null) },
                    label = { Text(DrawerScreen.History.title) },
                    selected = false, // No seleccionada ya que estamos en Dashboard
                    onClick = {
                        scope.launch { drawerState.close() }
                        onDrawerItemClicked(DrawerScreen.History)
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                AppBar(
                    onNavigationIconClick = {
                        scope.launch {
                            drawerState.open()
                        }
                    }
                )
            },
            floatingActionButton = {
                Column(horizontalAlignment = Alignment.End) {
                    // El DropdownMenu se posiciona respecto al Composable que lo contiene
                    DropdownMenu(
                        expanded = fabMenuExpanded,
                        onDismissRequest = { fabMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Go Online") },
                            onClick = {
                                onFabOptionSelected(FabMenuOption.GoOnline)
                                fabMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Go Offline") },
                            onClick = {
                                onFabOptionSelected(FabMenuOption.GoOffline)
                                fabMenuExpanded = false
                            }
                        )
                    }
                    // El FAB
                    FloatingActionButton(onClick = { fabMenuExpanded = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Options")
                    }
                }
            }
        ) { paddingValues ->
            // Contenido principal de la pantalla (el icono online/offline)
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val statusIcon = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff
                val statusText = if (isOnline) "Online" else "Offline"
                val statusColor = if (isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = statusText,
                        tint = statusColor,
                        modifier = Modifier.size(96.dp) // Tamaño grande para el icono central
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = statusText, style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBar(
    onNavigationIconClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Dashboard") },
        navigationIcon = {
            IconButton(onClick = onNavigationIconClick) {
                Icon(Icons.Default.Menu, contentDescription = "Toggle drawer")
            }
        }
    )
}

// Puedes usar un Preview para ver cómo se ve la pantalla
@Preview(showBackground = true)
@Composable
fun DashboardScreenPreviewOnline() {
    DashboardScreen(isOnline = true, onFabOptionSelected = {}, onDrawerItemClicked = {})
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenPreviewOffline() {
    DashboardScreen(isOnline = false, onFabOptionSelected = {}, onDrawerItemClicked = {})
}