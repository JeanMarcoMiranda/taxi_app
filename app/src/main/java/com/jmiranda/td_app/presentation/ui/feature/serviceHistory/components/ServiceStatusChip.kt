package com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class ServiceStatus(val displayName: String) {
    ACTIVE("Activo"),
    COMPLETED("Completado"),
    CANCELLED("Cancelado"),
    PENDING("Pendiente")
}

@Composable
fun ServiceStatusChip(
    status: com.jmiranda.td_app.presentation.ui.feature.serviceHistory.ServiceStatus,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    AssistChip(
        onClick = { },
        label = {
            Text(
                text = status.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = color
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = color.copy(alpha = 0.1f),
            labelColor = color,
            leadingIconContentColor = color
        ),
        border = BorderStroke(
            width = 1.dp, // Adjust the width as needed
            color = color.copy(alpha = 0.5f)
        ),
        modifier = modifier
    )
}