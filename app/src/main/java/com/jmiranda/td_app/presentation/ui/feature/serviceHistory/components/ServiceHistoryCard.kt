package com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.ServiceHistoryItem
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.ServiceStatus

data class ServiceHistoryItem(
    val serviceNumber: String,
    val idService: Int,
    val taxiNumber: String,
    val serviceDate: String,
    val serviceTime: String,
    val serviceStatus: ServiceStatus
)

@Composable
fun ServiceHistoryCard(
    service: ServiceHistoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor by remember(service.serviceStatus) {
        derivedStateOf {
            when (service.serviceStatus) {
                ServiceStatus.ACTIVE -> Color(0xFF4CAF50)
                ServiceStatus.COMPLETED -> Color(0xFF2196F3)
                ServiceStatus.CANCELLED -> Color(0xFFF44336)
                ServiceStatus.PENDING -> Color(0xFFFF9800)
            }
        }
    }

    val statusIcon by remember(service.serviceStatus) {
        derivedStateOf {
            when (service.serviceStatus) {
                ServiceStatus.ACTIVE -> Icons.Default.PlayArrow
                ServiceStatus.COMPLETED -> Icons.Default.CheckCircle
                ServiceStatus.CANCELLED -> Icons.Default.Cancel
                ServiceStatus.PENDING -> Icons.Default.Schedule
            }
        }
    }

    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 8.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header with service number and status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Servicio ${service.serviceNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ServiceStatusChip(
                    status = service.serviceStatus,
                    color = statusColor,
                    icon = statusIcon
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Service details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ServiceDetailItem(
                    icon = Icons.Default.LocalTaxi,
                    label = "Taxi",
                    value = service.taxiNumber,
                    modifier = Modifier.weight(1f)
                )

                ServiceDetailItem(
                    icon = Icons.Default.CalendarToday,
                    label = "Fecha",
                    value = service.serviceDate,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            ServiceDetailItem(
                icon = Icons.Default.AccessTime,
                label = "Hora",
                value = service.serviceTime,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}