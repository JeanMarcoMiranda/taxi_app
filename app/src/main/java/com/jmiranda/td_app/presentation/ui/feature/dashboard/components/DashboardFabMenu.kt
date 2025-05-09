package com.jmiranda.td_app.presentation.ui.feature.dashboard.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

@Composable
fun DashboardFabMenu(
    isLoading: Boolean,
    isConnected: Boolean,
    onGoOnline: () -> Unit,
    onGoOffline: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    // Usando LocalDensity para manejar conversiones de densidad de píxeles
    val density = LocalDensity.current

    Box(contentAlignment = Alignment.BottomEnd) {
        FloatingActionButton(
            onClick = { menuExpanded = !menuExpanded },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Menu"
                )
            }
        }

        // Configurando el DropdownMenu para que aparezca justo encima del FAB
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            // Aquí está la corrección del posicionamiento
            offset = DpOffset(0.dp, (-15).dp),
            properties = PopupProperties(focusable = true)
        ) {
            DropdownMenuItem(
                text = { Text("Go Online") },
                onClick = {
                    onGoOnline()
                    menuExpanded = false
                },
                enabled = !isConnected && !isLoading,
                leadingIcon = {
                    Icon(
                        Icons.Default.CloudQueue,
                        contentDescription = "Go Online",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            DropdownMenuItem(
                text = { Text("Go Offline") },
                onClick = {
                    onGoOffline()
                    menuExpanded = false
                },
                enabled = isConnected && !isLoading,
                leadingIcon = {
                    Icon(
                        Icons.Default.CloudOff,
                        contentDescription = "Go Offline",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }
    }
}
