package com.jmiranda.td_app.presentation.ui.feature.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jmiranda.td_app.domain.model.ConnectionState
import org.koin.compose.viewmodel.koinViewModel
import com.jmiranda.td_app.R
import com.jmiranda.td_app.presentation.ui.LocalAuthToken
import com.jmiranda.td_app.presentation.ui.common.ConnectionStateIndicator

@Composable
fun OnboardingScreen(
    onNavigateToMain: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: OnboardingViewModel = koinViewModel()
) {
    val userToken = LocalAuthToken.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(key1 = Unit) {
        viewModel.setNavigationCallback(onNavigateToMain, onNavigateToLogin)
        viewModel.handleIntent(OnboardingIntent.InitializeConnection)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .systemBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Header Section
            HeaderSection()

            Spacer(modifier = Modifier.height(32.dp))

            // Connection Status
            ConnectionStateIndicator(
                connectionState = uiState.connectionState,
                onRetry = { viewModel.handleIntent(OnboardingIntent.RetryConnection) }
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Continue Button
            ContinueButton(
                enabled = uiState.isButtonEnabled && !uiState.isLoading,
                isLoading = uiState.isLoading,
                onClick = { viewModel.handleIntent(OnboardingIntent.Continue(userToken))}
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Connection Status Footer
            ConnectionStatusFooter(
                connectionState = uiState.connectionState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
fun HeaderSection() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = stringResource(R.string.app_logo_content_description),
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                }
                .animateContentSize(),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .graphicsLayer {
                    alpha = 1f
                    translationY = 0f
                }
                .animateContentSize()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ContinueButton(
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = if (enabled) 1f else 0.95f
                scaleY = if (enabled) 1f else 0.95f
            }
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
    ) {
        if (isLoading) {
            Text(
                text = "Loading...",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(
                text = stringResource(R.string.continue_button),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(
                    alpha = 0.38f
                )
            )
        }
    }
}

@Composable
fun ConnectionStatusFooter(
    connectionState: ConnectionState,
    modifier: Modifier = Modifier
) {
    val (statusText, textColor) = when (connectionState) {
        is ConnectionState.Connected -> stringResource(R.string.server_online) to MaterialTheme.colorScheme.primary
        is ConnectionState.Connecting -> stringResource(R.string.connecting) to MaterialTheme.colorScheme.onSurfaceVariant
        is ConnectionState.Reconnecting -> stringResource(R.string.reconnecting) to MaterialTheme.colorScheme.onSurfaceVariant
        is ConnectionState.Disconnected -> stringResource(R.string.server_offline) to MaterialTheme.colorScheme.error
        is ConnectionState.Error -> stringResource(
            R.string.error_template,
            connectionState.message
        ) to MaterialTheme.colorScheme.error
    }

    Text(
        text = statusText,
        style = MaterialTheme.typography.bodySmall,
        color = textColor,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}