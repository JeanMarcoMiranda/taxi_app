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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.R

// Tokens de diseño para consistencia
private object DesignTokens {
    val IndicatorSize = 14.dp
    val IconSize = 16.dp
    val SpacingSmall = 4.dp
    val SpacingMedium = 6.dp
    val SpacingLarge = 8.dp
    val FontSizeSmall = 12.sp
    val AnimationDuration = 300
    val PulseAnimationDuration = 800
}

// Configuración de estado para cada tipo de conexión
private data class StateConfig(
    val color: Color,
    val label: String,
    val showIcon: Boolean
)

@Composable
private fun getStateConfig(state: ConnectionState): StateConfig {
    return when (state) {
        is ConnectionState.Connected -> StateConfig(Color.Green, "Conectado", true)
        is ConnectionState.Connecting -> StateConfig(Color.Blue, "Conectando...", false)
        is ConnectionState.Disconnected -> StateConfig(Color.Gray, "Desconectado", false)
        is ConnectionState.Reconnecting -> StateConfig(Color.Yellow, "Reconectando...", false)
        is ConnectionState.Error -> StateConfig(Color.Red, "Error", true)
    }
}

@Composable
fun ConnectionStateIndicator(
    connectionState: ConnectionState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateConfig = getStateConfig(connectionState)
    val animatedColor by animateColorAsState(
        targetValue = stateConfig.color,
        animationSpec = tween(durationMillis = DesignTokens.AnimationDuration)
    )

    Column(
        modifier = modifier.padding(
            horizontal = DesignTokens.SpacingLarge,
            vertical = DesignTokens.SpacingSmall
        ),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.SpacingLarge),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicador y etiqueta
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.SpacingMedium)
        ) {
            ConnectionIndicator(
                state = connectionState,
                color = animatedColor,
                showIcon = stateConfig.showIcon
            )
            Text(
                text = stateConfig.label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.FontSizeSmall),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Mensaje de error (si aplica)
            if (connectionState is ConnectionState.Error && connectionState.message != null) {
                Text(
                    text = "Failed to connect: try again",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = DesignTokens.SpacingLarge)
                )
            }
        }

        if(connectionState is ConnectionState.Error) {
            // Botón de reintento
            RetryButton(onClick = onRetry)
        }
    }
}

@Composable
private fun ConnectionIndicator(
    state: ConnectionState,
    color: Color,
    showIcon: Boolean
) {
    if (showIcon) {
        Icon(
            imageVector = if (state is ConnectionState.Connected) Icons.Default.CheckCircle else Icons.Default.Error,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(DesignTokens.IndicatorSize)
        )
    } else {
        val isPulsing = state is ConnectionState.Connecting || state is ConnectionState.Reconnecting
        val alpha = if (isPulsing) {
            val infiniteTransition = rememberInfiniteTransition()
            infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(DesignTokens.PulseAnimationDuration, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                )
            ).value
        } else {
            1f
        }

        Box(
            modifier = Modifier
                .size(DesignTokens.IndicatorSize)
                .clip(CircleShape)
                .background(color)
                .alpha(alpha)
        )
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(DesignTokens.SpacingMedium))
            .padding(
                horizontal = DesignTokens.SpacingLarge,
                vertical = DesignTokens.SpacingSmall
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.SpacingSmall)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.retry_button_content_description),
                modifier = Modifier.size(DesignTokens.IconSize),
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = stringResource(R.string.retry_button),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}