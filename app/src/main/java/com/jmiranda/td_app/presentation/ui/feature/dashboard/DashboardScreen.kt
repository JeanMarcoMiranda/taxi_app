package com.jmiranda.td_app.presentation.ui.feature.dashboard

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jmiranda.td_app.presentation.ui.LocalAuthToken
import com.jmiranda.td_app.presentation.ui.LocalCurrentUser
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.LocalIsLoggedIn
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val TAG = "DashboardScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = koinViewModel()) {
    // GlobalState
    val currentUser = LocalCurrentUser.current
    val isLoggedIn = LocalIsLoggedIn.current
    val authToken = LocalAuthToken.current
    val currentUserId = currentUser?.id

    Log.d(TAG, "This is the user currentState: ${isLoggedIn}")
    Log.d(TAG, "This is the user token: ${authToken}")
    Log.d(TAG, "This is the user: ${currentUser}")

    // ViewModel State
    val state by viewModel.state.collectAsStateWithLifecycle()
    var menuExpanded by remember { mutableStateOf(false) }
    val drawerState = LocalDrawerState.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val fabOffset = remember { mutableStateOf(Offset(0f, 0f)) }

    // Handle Effects
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DashboardEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }

                is DashboardEffect.ShowErrorToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // To go offline when the aplication stops
    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "DashboardScreen is being disposed. Checking state...")
            // Verificamos si está conectado Y si tenemos la info necesaria antes de intentar desconectar
            if (state.isConnected && currentUserId != null && authToken != null) {
                Log.d(TAG, "User is connected, attempting to go offline on dispose.")
                viewModel.handleIntent(
                    DashboardIntent.GoOffline(currentUserId, authToken)
                )
            } else {
                Log.d(TAG, "User is not connected or missing auth data. Not sending GoOffline intent.")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                drawerState.apply {
                                    if (isClosed) open() else close()
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                title = { Text("Dashboard") },
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .onGloballyPositioned { coordinates ->
                            // Calculamos la posición del FAB para alinear el menú
                            fabOffset.value = Offset(
                                x = coordinates.size.width.toFloat(),
                                y = -coordinates.size.height.toFloat()
                            )
                        }
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    // Alineamos el menú encima del FAB
                    offset = DpOffset(
                        x = (-fabOffset.value.x).dp / 2,
                        y = (-fabOffset.value.y - 16).dp // 16.dp de separación
                    ),
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                ) {
                    DropdownMenuItem(
                        text = { Text("Go Online") },
                        onClick = {
                            if (currentUserId != null && authToken != null) {
                                viewModel.handleIntent(
                                    DashboardIntent.GoOnline(
                                        currentUserId,
                                        authToken
                                    )
                                )
                                menuExpanded = false
                            } else {
                                Toast.makeText(
                                    context,
                                    "Usuario no autenticado",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = !state.isConnected && !state.isLoading,
                        leadingIcon = {
                            Icon(
                                Icons.Default.CloudQueue,
                                contentDescription = null,
                                tint = if (!state.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = 0.38f
                                )
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Go Offline") },
                        onClick = {
                            if (currentUserId != null && authToken != null) {
                                viewModel.handleIntent(
                                    DashboardIntent.GoOffline(
                                        currentUserId,
                                        authToken
                                    )
                                )
                                menuExpanded = false
                            } else {
                                Toast.makeText(
                                    context,
                                    "Usuario no autenticado",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = state.isConnected && !state.isLoading,
                        leadingIcon = {
                            Icon(
                                Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (state.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = 0.38f
                                )
                            )
                        }
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (state.isConnected) Icons.Default.CloudQueue else Icons.Default.CloudOff,
                contentDescription = if (state.isConnected) "Connected" else "Disconnected",
                modifier = Modifier.size(100.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (state.isConnected) "Connected" else "Disconnected",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }
}