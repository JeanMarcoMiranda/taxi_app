package com.jmiranda.td_app.presentation.ui.feature.dashboard

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jmiranda.td_app.presentation.ui.LocalAuthToken
import com.jmiranda.td_app.presentation.ui.LocalCurrentUser
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.LocalIsLoggedIn
import com.jmiranda.td_app.presentation.ui.feature.dashboard.components.DashboardFabMenu
import com.jmiranda.td_app.presentation.ui.feature.dashboard.components.DashboardTopBar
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

    // ViewModel State
    val state by viewModel.state.collectAsStateWithLifecycle()
    val drawerState = LocalDrawerState.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
//    var menuExpanded by remember { mutableStateOf(false) }
//    val fabOffset = remember { mutableStateOf(Offset(0f, 0f)) }

    // Bottom sheet state
    val sheetState = rememberModalBottomSheetState()
    var showBottomSheet by remember { mutableStateOf(false) }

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
                Log.d(
                    TAG,
                    "User is not connected or missing auth data. Not sending GoOffline intent."
                )
            }
        }
    }

    Scaffold(
        topBar = {
            DashboardTopBar {
                scope.launch {
                    drawerState.apply {
                        if (isClosed) open() else close()
                    }
                }
            }
        },
        floatingActionButton = {
            DashboardFabMenu(
                isLoading = state.isLoading,
                isConnected = state.isConnected,
                onGoOnline = {
                    if (currentUserId != null && authToken != null) {
                        viewModel.handleIntent(
                            DashboardIntent.GoOnline(
                                currentUserId,
                                authToken
                            )
                        )
                    } else {
                        Toast.makeText(
                            context,
                            "Usuario no autenticado",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onGoOffline = {
                    if (currentUserId != null && authToken != null) {
                        viewModel.handleIntent(
                            DashboardIntent.GoOffline(
                                currentUserId,
                                authToken
                            )
                        )
                    } else {
                        Toast.makeText(
                            context,
                            "Usuario no autenticado",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onShowPickupRequest = { showBottomSheet = true }
            )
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

        // Bottom Sheet
        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = sheetState,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "To Pick Up",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = "Requested by: John Doe",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "Pickup Address: 123 Main St, City",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { /* TODO: Handle Accept */ },
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text("Aceptar")
                        }
                        Button(
                            onClick = { /* TODO: Handle Decline */ },
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp)
                        ) {
                            Text("Declinar")
                        }
                    }
                }
            }
        }
    }
}