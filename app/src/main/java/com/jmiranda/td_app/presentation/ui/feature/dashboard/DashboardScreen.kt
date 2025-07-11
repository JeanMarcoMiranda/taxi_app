package com.jmiranda.td_app.presentation.ui.feature.dashboard

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.jmiranda.td_app.R
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.model.formatFullAddress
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
fun DashboardScreen(
    viewModel: DashboardViewModel = koinViewModel(),
    onNavigateToOnboarding: () -> Unit
) {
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
                    Toast.makeText(
                        context,
                        context.getString(
                            when (effect.message) {
                                "User is online" -> R.string.user_online
                                "User is offline" -> R.string.user_offline
                                "Connected to server" -> R.string.connected_to_server
                                "Disconnected from server" -> R.string.disconnected_from_server
                                "Heading to pickup location" -> R.string.going_to_pickup_confirmed
                                "Waiting for user" -> R.string.waiting_for_user
                                "Service in progress" -> R.string.service_in_progress
                                "Service accepted" -> R.string.service_accepted
                                "Service declined" -> R.string.service_declined
                                "Service completed" -> R.string.service_completed
                                "State updated successfully" -> R.string.state_updated_successfully
                                "Initiating call to client" -> R.string.initiating_call
                                "Address copied to clipboard" -> R.string.address_copied
                                else -> R.string.state_updated_successfully // Fallback
                            }
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                    if (effect.message == "Initiating call to client") {
                        val clientPhone = state.userService?.payload?.clientPhone
                        if (!clientPhone.isNullOrBlank()) {
                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:$clientPhone")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.call_initiation_error),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.client_phone_unavailable),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                is DashboardEffect.ShowErrorToast -> {
                    Toast.makeText(
                        context,
                        context.getString(
                            when (effect.message) {
                                "Error sending connection request" -> R.string.connection_request_error
                                "Error sending disconnection request" -> R.string.disconnection_request_error
                                "Error accepting service" -> R.string.accept_service_error
                                "Error confirming arrival" -> R.string.confirm_arrival_error
                                "Error confirming pickup" -> R.string.confirm_pickup_error
                                "Error completing service" -> R.string.complete_service_error
                                "User could not connect or disconnect" -> R.string.user_connection_failed
                                "Error updating state" -> R.string.state_update_error
                                "Error sending call request" -> R.string.call_request_error
                                "Client phone number not available" -> R.string.client_phone_unavailable
                                "Error copying address" -> R.string.copy_address_error
                                else -> R.string.error // Fallback
                            }
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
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
                    Toast.makeText(
                        context,
                        context.getString(
                            when (effect.message) {
                                "Service declined" -> R.string.service_declined
                                "Service completed" -> R.string.service_completed
                                "Service canceled" -> R.string.service_canceled
                                else -> R.string.state_updated_successfully // Fallback
                            }
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                    if (effect.message == context.getString(R.string.service_declined) ||
                        effect.message == context.getString(R.string.service_completed)
                    ) {
                        showBottomSheet = false
                    }
                }

                is DashboardEffect.NavigateToOnboarding -> {
                    onNavigateToOnboarding()
                }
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
    val context = LocalContext.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Default.CloudQueue else Icons.Default.CloudOff,
            contentDescription = stringResource(
                if (isConnected) R.string.connected else R.string.disconnected
            ),
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Text(
            text = stringResource(
                if (isConnected) R.string.connected else R.string.disconnected
            ),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        errorMessage?.let {
            Text(
                text = stringResource(R.string.connection_error, it),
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
        title = {
            Text(
                text = stringResource(R.string.confirm_action_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = stringResource(R.string.confirm_action_message, action),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        },
        modifier = Modifier.padding(16.dp) // Espaciado MD3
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
        dragHandle = null,
        modifier = Modifier.navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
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
                        text = stringResource(R.string.unknown_service_state),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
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
        text = stringResource(R.string.pending_ride),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(userService = userService)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
            modifier = Modifier.weight(1f)
        ) {
            Text(stringResource(R.string.accept_button))
        }

        OutlinedButton(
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
            modifier = Modifier.weight(1f)
        ) {
            Text(stringResource(R.string.decline_button))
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
    val context = LocalContext.current
    Text(
        text = stringResource(R.string.going_to_pickup),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(userService = userService)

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
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Text(stringResource(R.string.arrived_to_location_button))
    }

    OutlinedButton(
        onClick = {
            onHandleIntent(
                DashboardIntent.CopyDirectionToClipboard(
                    context = context,
                    direction = userService.payload.formatFullAddress()
                )
            )
        },
        modifier = Modifier
            .fillMaxWidth(),
    ) {
        Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = stringResource(R.string.copy_address_button),
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(stringResource(R.string.copy_address_button))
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
        text = stringResource(R.string.confirm_pickup),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(userService = userService)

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
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Text(stringResource(R.string.user_picked_up_button))
    }

    Button(
        onClick = {
            if (currentUserId != null && authToken != null) {
                onHandleIntent(
                    DashboardIntent.CallToClient(
                        currentUserId,
                        authToken
                    )
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Text(stringResource(R.string.call_client_button))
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
        text = stringResource(R.string.on_service),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 16.dp)
    )

    ServiceClientInfo(userService = userService)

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
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Text(stringResource(R.string.complete_service_button))
    }
}

@Composable
private fun ServiceClientInfo(
    userService: WebSocketMessage.UserService,
    modifier: Modifier = Modifier
) {
    val payload = userService.payload

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header con título
        Text(
            text = stringResource(R.string.client_information_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Información del cliente agrupada
        ClientInfoSection(
            title = stringResource(R.string.contact_details_section),
            items = listOf(
                ClientInfoItem(
                    icon = Icons.Default.Person,
                    label = stringResource(R.string.client_name),
                    value = payload.clientName,
                    contentDescription = stringResource(R.string.client_icon_description)
                ),
                ClientInfoItem(
                    icon = Icons.Default.Call,
                    label = stringResource(R.string.phone_number),
                    value = payload.clientPhone,
                    contentDescription = stringResource(R.string.contact_icon_description),
                    isClickable = true,
                    onClick = { /* Acción para llamar */ }
                )
            )
        )

        // Información de ubicación agrupada
        ClientInfoSection(
            title = stringResource(R.string.pickup_location_section),
            items = listOf(
                ClientInfoItem(
                    icon = Icons.Outlined.LocationOn,
                    label = stringResource(R.string.pickup_address),
                    value = payload.clientPickupAddress,
                    contentDescription = stringResource(R.string.pickup_icon_description),
                    maxLines = 2
                ),
                ClientInfoItem(
                    icon = Icons.Outlined.LocationCity,
                    label = stringResource(R.string.city_country),
                    value = "${payload.clientPickupCity}, ${payload.clientPickupCountry}",
                    contentDescription = stringResource(R.string.location_icon_description)
                ),
                ClientInfoItem(
                    icon = Icons.Outlined.LocationOn,
                    label = stringResource(R.string.zip_code),
                    value = payload.clientPickupZip,
                    contentDescription = stringResource(R.string.zip_icon_description)
                )
            )
        )
    }
}

@Composable
private fun ClientInfoSection(
    title: String,
    items: List<ClientInfoItem>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        items.forEach { item ->
            ClientInfoRow(item = item)
        }
    }
}

@Composable
private fun ClientInfoRow(
    item: ClientInfoItem,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (item.isClickable) {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = MaterialTheme.colorScheme.primary)
                        ) { item.onClick?.invoke() }
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                } else {
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                }
            ),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.contentDescription,
            modifier = Modifier
                .size(20.dp)
                .padding(top = 2.dp), // Pequeño ajuste para alineación visual
            tint = if (item.isClickable) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = item.value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = item.maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (item.isClickable) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Data class para organizar la información
private data class ClientInfoItem(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val contentDescription: String,
    val maxLines: Int = 1,
    val isClickable: Boolean = false,
    val onClick: (() -> Unit)? = null
)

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
            context.getString(R.string.unauthenticated_user),
            Toast.LENGTH_SHORT
        ).show()
    }
}
