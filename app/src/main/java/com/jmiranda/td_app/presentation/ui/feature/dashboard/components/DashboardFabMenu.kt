package com.jmiranda.td_app.presentation.ui.feature.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

@Composable
fun DashboardFabMenu(
    isLoading: Boolean,
    isConnected: Boolean,
    onGoOnline: () -> Unit,
    onGoOffline: () -> Unit,
    onShowPickupRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val fabOffset = remember { mutableStateOf(Offset(0f, 0f)) }

    Box {
        FloatingActionButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.onGloballyPositioned { coordinates ->
                fabOffset.value = Offset(
                    coordinates.size.width.toFloat(),
                    -coordinates.size.height.toFloat()
                )
            }
        ) {
            if (isLoading) {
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
            offset = DpOffset((-fabOffset.value.x).dp / 2, (-fabOffset.value.y - 16).dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        ) {
            DropdownMenuItem(
                text = { Text("Go Online") },
                onClick = {
                    onGoOnline()
                    menuExpanded = false
                },
                enabled = !isConnected && !isLoading,
                leadingIcon = {
                    Icon(Icons.Default.CloudQueue, contentDescription = null)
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
                    Icon(Icons.Default.CloudOff, contentDescription = null)
                }
            )
            DropdownMenuItem(
                text = { Text("Show Pickup Request") },
                onClick = {
                    onShowPickupRequest()
                    menuExpanded = false
                },
                enabled = isConnected && !isLoading,
                leadingIcon = {
                    Icon(Icons.Default.CloudQueue, contentDescription = null)
                }
            )
        }
    }
}
