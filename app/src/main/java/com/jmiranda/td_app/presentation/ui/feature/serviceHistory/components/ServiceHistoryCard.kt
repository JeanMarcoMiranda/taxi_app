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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.domain.model.WebSocketMessage

enum class ServiceStatus(val displayName: String, val color: Color, val icon: ImageVector) {
    ACTIVE("Activo", Color(0xFF4CAF50), Icons.Default.PlayArrow),
    DONE("Completado", Color(0xFF2196F3), Icons.Default.CheckCircle),
    CANCELED("Cancelado", Color(0xFFF44336), Icons.Default.Cancel),
    PENDING("Pendiente", Color(0xFFFF9800), Icons.Default.Schedule);

    companion object {
        // Función para mapear la cadena de estado del backend a nuestro enum
        fun fromString(statusString: String): ServiceStatus {
            return entries.firstOrNull { it.name.equals(statusString, ignoreCase = true) }
                ?: PENDING // Valor predeterminado si no se encuentra el estado
        }
    }
}

@Composable
fun ServiceHistoryCard(
    service: WebSocketMessage.ServiceHistoryResponse.ServiceHistoryMessage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Mapea la cadena de estado del servicio a tu enum ServiceStatus
    val serviceStatusEnum = remember(service.service_status) {
        ServiceStatus.fromString(service.service_status)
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
            containerColor = MaterialTheme.colorScheme.surfaceVariant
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
                    text = "Servicio ${service.service_number}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ServiceStatusChip(
                    status = serviceStatusEnum,
                    color = serviceStatusEnum.color,
                    icon = serviceStatusEnum.icon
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
                    value = service.taxi_number,
                    modifier = Modifier.weight(1f)
                )

                ServiceDetailItem(
                    icon = Icons.Default.CalendarToday,
                    label = "Fecha",
                    value = service.service_date,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            ServiceDetailItem(
                icon = Icons.Default.AccessTime,
                label = "Hora",
                value = service.service_time,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}