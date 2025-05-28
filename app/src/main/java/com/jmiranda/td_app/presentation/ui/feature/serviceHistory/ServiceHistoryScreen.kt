package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryTopBar
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryCard
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryEmptyState
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.LoadingState
import kotlinx.coroutines.launch

// Models/Data Classes
data class ServiceHistoryItem(
    val serviceNumber: String,
    val idService: Int,
    val taxiNumber: String,
    val serviceDate: String,
    val serviceTime: String,
    val serviceStatus: ServiceStatus
)

enum class ServiceStatus(val displayName: String) {
    ACTIVE("Activo"),
    COMPLETED("Completado"),
    CANCELLED("Cancelado"),
    PENDING("Pendiente")
}

@Composable
fun ServiceHistoryScreen(
    services: List<ServiceHistoryItem> = emptyList(),
    isLoading: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    onServiceClick: ((ServiceHistoryItem) -> Unit)? = null
) {
    val drawerState = LocalDrawerState.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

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
            when {
                isLoading && services.isEmpty() -> {
                    LoadingState(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                services.isEmpty() -> {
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
                        // Refresh indicator at the top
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

                        items(
                            items = services,
                            key = { it.idService }
                        ) { service ->
                            ServiceHistoryCard(
                                service = service,
                                onClick = { onServiceClick?.invoke(service) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Add refresh button at the bottom if needed
                        if (onRefresh != null) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = { onRefresh.invoke() },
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
}


// Sample data for testing
fun getSampleServices(): List<ServiceHistoryItem> = listOf(
    ServiceHistoryItem(
        serviceNumber = "9-1705",
        idService = 58,
        taxiNumber = "45",
        serviceDate = "17-05-2025",
        serviceTime = "08:47:54",
        serviceStatus = ServiceStatus.ACTIVE
    ),
    ServiceHistoryItem(
        serviceNumber = "8-1705",
        idService = 57,
        taxiNumber = "32",
        serviceDate = "16-05-2025",
        serviceTime = "14:30:22",
        serviceStatus = ServiceStatus.COMPLETED
    ),
    ServiceHistoryItem(
        serviceNumber = "7-1705",
        idService = 56,
        taxiNumber = "45",
        serviceDate = "15-05-2025",
        serviceTime = "09:15:10",
        serviceStatus = ServiceStatus.CANCELLED
    ),
    ServiceHistoryItem(
        serviceNumber = "6-1705",
        idService = 55,
        taxiNumber = "28",
        serviceDate = "14-05-2025",
        serviceTime = "16:42:33",
        serviceStatus = ServiceStatus.PENDING
    )
)