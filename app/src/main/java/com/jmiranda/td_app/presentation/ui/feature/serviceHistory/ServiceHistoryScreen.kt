package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.presentation.ui.LocalAuthToken
import com.jmiranda.td_app.presentation.ui.LocalCurrentUser
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryTopBar
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryCard
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryEmptyState
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.LoadingState
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun ServiceHistoryScreen(
    onServiceClick: ((WebSocketMessage.ServiceHistoryResponse.ServiceHistoryMessage) -> Unit)? = null,
    // Koin se encarga de inyectar el ViewModel, no necesitas ViewModelFactory aquí
    viewModel: ServiceHistoryViewModel = koinViewModel()
) {
    // Observa el estado del ViewModel
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current // Para mostrar Toasts
    val token = LocalAuthToken.current
    val userId = LocalCurrentUser.current?.id

    LaunchedEffect(Unit) {
        if(token != null && userId != null) {
            viewModel.handleIntent(ServiceHistoryIntent.RefreshServiceHistory(userId, token))
        }
    }

    // Observa los efectos del ViewModel
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is ServiceHistoryEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is ServiceHistoryEffect.ShowErrorToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val drawerState = LocalDrawerState.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Manejar el error general si existe
    state.errorMessage?.let { message ->
        LaunchedEffect(message) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            // Si quieres limpiar el mensaje de error para que no se muestre de nuevo en cada recomposición,
            // necesitarías un método en tu ViewModel para `clearErrorMessage()`
            // viewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            ServiceHistoryTopBar(
                onMenuClick = {
                    scope.launch {
                        drawerState.apply {
                            if (isClosed) open() else close()
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val services = state.serviceHistory
            val isLoading = state.isLoading

            when {
                isLoading && services.isNullOrEmpty() -> {
                    LoadingState(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                services.isNullOrEmpty() -> {
                    ServiceHistoryEmptyState(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isLoading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        services?.let {
                            items(
                                items = it,
                                key = { service -> service.id_service }
                            ) { service ->
                                ServiceHistoryCard(
                                    service = service,
                                    onClick = { onServiceClick?.invoke(service) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if(userId != null && token != null) {
                                            viewModel.handleIntent(
                                                ServiceHistoryIntent.RefreshServiceHistory(
                                                    userId = userId,
                                                    token = token
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isLoading
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text("Actualizar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}