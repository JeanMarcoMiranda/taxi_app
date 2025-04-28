package com.jmiranda.td_app.presentation.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jmiranda.td_app.domain.model.ConnectionState

@Composable
fun ConnectionStateIndicator(
    connectionState: ConnectionState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp), // Reduced vertical padding for compactness
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp) // Consistent spacing between elements
    ) {
        // Determine color, label, and icon based on state
        val (color, label, showIcon) = when (connectionState) {
            is ConnectionState.Connected -> Triple(Color.Green, "Conectado", true)
            is ConnectionState.Connecting -> Triple(Color.Blue, "Conectando...", false)
            is ConnectionState.Disconnected -> Triple(Color.Gray, "Desconectado", false)
            is ConnectionState.Reconnecting -> Triple(Color.Yellow, "Reconectando...", false)
            is ConnectionState.Error -> Triple(Color.Red, "Error", true)
        }

        val animatedColor by animateColorAsState(
            targetValue = color,
            animationSpec = tween(durationMillis = 300)
        )

        // Indicator or Icon
        if (showIcon) {
            Icon(
                imageVector = if (connectionState is ConnectionState.Connected) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = label,
                tint = animatedColor,
                modifier = Modifier.size(14.dp) // Smaller icon for minimalism
            )
        } else {
            // Pulsing indicator for connecting/reconnecting states
            val infiniteTransition = rememberInfiniteTransition()
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(800, easing = LinearEasing), // Slightly faster animation
                    repeatMode = RepeatMode.Reverse
                )
            )

            Box(
                modifier = Modifier
                    .size(14.dp) // Smaller size for minimalism
                    .clip(CircleShape)
                    .background(animatedColor)
                    .alpha(if (connectionState is ConnectionState.Connecting || connectionState is ConnectionState.Reconnecting) alpha else 1f)
            )
        }

        // Label
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), // Smaller font for compactness
            color = MaterialTheme.colorScheme.onSurface
        )

        // Error message if applicable
        if (connectionState is ConnectionState.Error) {
            Text(
                text = ": ${connectionState.message}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}