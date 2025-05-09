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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.presentation.ui.LocalAuthToken
import com.jmiranda.td_app.presentation.ui.LocalCurrentUser
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.feature.dashboard.components.DashboardFabMenu
import com.jmiranda.td_app.presentation.ui.feature.dashboard.components.DashboardTopBar
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private const val TAG = "DashboardScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = koinViewModel()) {
    // Global state
    val currentUser = LocalCurrentUser.current
    val authToken = LocalAuthToken.current
    val currentUserId = currentUser?.id
    val drawerState = LocalDrawerState.current

    // ViewModel state
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Local state
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { false } // Prevent manual dismissal
    )
    var showBottomSheet by remember { mutableStateOf(false) }
    var showConfirmationDialog by remember { mutableStateOf(false) }
    var confirmationAction by remember { mutableStateOf("") }
    var onConfirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Handle side effects
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is DashboardEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is DashboardEffect.ShowErrorToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is DashboardEffect.ShowServiceBottomSheet -> {
                    showBottomSheet = true
                }
                is DashboardEffect.ShowConfirmationDialog -> {
                    confirmationAction = effect.action
                    onConfirmAction = effect.onConfirm
                    showConfirmationDialog = true
                }
                is DashboardEffect.ActionConfirmed -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                    if (effect.message == "Servicio declinado" || effect.message == "Servicio completado") {
                        showBottomSheet = false
                    }
                }
            }
        }
    }

    // Handle lifecycle
    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "DashboardScreen is being disposed. Checking state...")
            if (state.isConnected && currentUserId != null && authToken != null) {
                Log.d(TAG, "User is connected, attempting to go offline on dispose.")
                viewModel.handleIntent(DashboardIntent.GoOffline(currentUserId, authToken))
            } else {
                Log.d(TAG, "User is not connected or missing auth data. Not sending GoOffline intent.")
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
                    handleConnectionAction(
                        currentUserId = currentUserId,
                        authToken = authToken,
                        context = context
                    ) { userId, token ->
                        viewModel.handleIntent(DashboardIntent.GoOnline(userId, token))
                    }
                },
                onGoOffline = {
                    handleConnectionAction(
                        currentUserId = currentUserId,
                        authToken = authToken,
                        context = context
                    ) { userId, token ->
                        viewModel.handleIntent(DashboardIntent.GoOffline(userId, token))
                    }
                },
            )
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        // Main content - Connection status
        ConnectionStatusDisplay(
            isConnected = state.isConnected,
            errorMessage = state.errorMessage,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding()
        )

        // Confirmation Dialog
        if (showConfirmationDialog) {
            ConfirmationDialog(
                action = confirmationAction,
                onConfirm = {
                    onConfirmAction?.invoke()
                    showConfirmationDialog = false
                },
                onDismiss = { showConfirmationDialog = false }
            )
        }

        // Service Bottom Sheet
        if (showBottomSheet && state.userService != null) {
            ServiceBottomSheet(
                userService = state.userService!!,
                serviceStage = state.serviceStage,
                currentUserId = currentUserId,
                authToken = authToken,
                onHandleIntent = viewModel::handleIntent,
                sheetState = sheetState
            )
        }
    }
}

@Composable
private fun ConnectionStatusDisplay(
    isConnected: Boolean,
    errorMessage: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Default.CloudQueue else Icons.Default.CloudOff,
            contentDescription = if (isConnected) "Connected" else "Disconnected",
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Text(
            text = if (isConnected) "Connected" else "Disconnected",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        errorMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun ConfirmationDialog(
    action: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmar Acción") },
        text = { Text("¿Estás seguro de que deseas $action?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceBottomSheet(
    userService: WebSocketMessage.UserService,
    serviceStage: String?,
    currentUserId: Int?,
    authToken: String?,
    onHandleIntent: (DashboardIntent) -> Unit,
    sheetState: androidx.compose.material3.SheetState
) {
    ModalBottomSheet(
        onDismissRequest = {}, // Prevent dismissing
        sheetState = sheetState,
        modifier = Modifier.navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (serviceStage) {
                "pending" -> PendingServiceContent(
                    userService = userService,
                    currentUserId = currentUserId,
                    authToken = authToken,
                    onHandleIntent = onHandleIntent
                )
                "topickup" -> ToPickupServiceContent(
                    userService = userService,
                    currentUserId = currentUserId,
                    authToken = authToken,
                    onHandleIntent = onHandleIntent
                )
                "waiting" -> WaitingServiceContent(
                    userService = userService,
                    currentUserId = currentUserId,
                    authToken = authToken,
                    onHandleIntent = onHandleIntent
                )
                "todropoff" -> ToDropoffServiceContent(
                    userService = userService,
                    currentUserId = currentUserId,
                    authToken = authToken,
                    onHandleIntent = onHandleIntent
                )
                else -> {
                    Text(
                        text = "Estado de servicio desconocido",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingServiceContent(
    userService: WebSocketMessage.UserService,
    currentUserId: Int?,
    authToken: String?,
    onHandleIntent: (DashboardIntent) -> Unit
) {
    Text(
        text = "Pending Ride",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(
        clientName = userService.payload.clientName,
        address = userService.payload.clientPickupAddress
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Button(
            onClick = {
                if (currentUserId != null && authToken != null) {
                    onHandleIntent(
                        DashboardIntent.AcceptService(
                            userService.payload.serviceId,
                            currentUserId,
                            authToken
                        )
                    )
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text("Aceptar")
        }

        Button(
            onClick = {
                if (currentUserId != null && authToken != null) {
                    onHandleIntent(
                        DashboardIntent.DeclineService(
                            userService.payload.serviceId,
                            currentUserId,
                            authToken
                        )
                    )
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        ) {
            Text("Declinar")
        }
    }
}

@Composable
private fun ToPickupServiceContent(
    userService: WebSocketMessage.UserService,
    currentUserId: Int?,
    authToken: String?,
    onHandleIntent: (DashboardIntent) -> Unit
) {
    Text(
        text = "Going to pick-up location",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(
        clientName = userService.payload.clientName,
        address = userService.payload.clientPickupAddress
    )

    Button(
        onClick = {
            if (currentUserId != null && authToken != null) {
                onHandleIntent(
                    DashboardIntent.ArrivedToPickup(
                        currentUserId,
                        authToken
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Arrived to location")
    }
}

@Composable
private fun WaitingServiceContent(
    userService: WebSocketMessage.UserService,
    currentUserId: Int?,
    authToken: String?,
    onHandleIntent: (DashboardIntent) -> Unit
) {
    Text(
        text = "Confirm pick-up",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(
        clientName = userService.payload.clientName,
        address = userService.payload.clientPickupAddress
    )

    Button(
        onClick = {
            if (currentUserId != null && authToken != null) {
                onHandleIntent(
                    DashboardIntent.ConfirmPickup(
                        currentUserId,
                        authToken
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("User Picked-up")
    }
}

@Composable
private fun ToDropoffServiceContent(
    userService: WebSocketMessage.UserService,
    currentUserId: Int?,
    authToken: String?,
    onHandleIntent: (DashboardIntent) -> Unit
) {
    Text(
        text = "On service",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(
        clientName = userService.payload.clientName,
        address = userService.payload.clientPickupAddress
    )

    Button(
        onClick = {
            if (currentUserId != null && authToken != null) {
                onHandleIntent(
                    DashboardIntent.CompleteService(
                        currentUserId,
                        authToken
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Complete Service")
    }
}

@Composable
private fun ServiceClientInfo(
    clientName: String,
    address: String
) {
    Text(
        text = "Requested by: $clientName",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(bottom = 8.dp)
    )

    Text(
        text = "Pickup Address: $address",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(bottom = 16.dp)
    )
}

private fun handleConnectionAction(
    currentUserId: Int?,
    authToken: String?,
    context: android.content.Context,
    action: (Int, String) -> Unit
) {
    if (currentUserId != null && authToken != null) {
        action(currentUserId, authToken)
    } else {
        Toast.makeText(
            context,
            "Usuario no autenticado",
            Toast.LENGTH_SHORT
        ).show()
    }
}