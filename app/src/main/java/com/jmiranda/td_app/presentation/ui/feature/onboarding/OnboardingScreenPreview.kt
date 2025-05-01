package com.jmiranda.td_app.presentation.ui.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.presentation.ui.common.ConnectionStateIndicator

@Composable
fun OnboardingScreenPreview(
    uiState: OnboardingUiState,
    onRetry: () -> Unit = {},
    onContinue: () -> Unit = {}
) {
    Surface {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HeaderSection()
            Spacer(modifier = Modifier.height(32.dp))
            ConnectionStateIndicator(connectionState = uiState.connectionState)
            Spacer(modifier = Modifier.height(16.dp))
            ErrorSection(
                errorMessage = uiState.errorMessage,
                onRetry = onRetry
            )
            Spacer(modifier = Modifier.height(32.dp))
            ContinueButton(
                enabled = uiState.isButtonEnabled,
                onClick = onContinue
            )
            Spacer(modifier = Modifier.height(16.dp))
            ConnectionStatusFooter(
                connectionState = uiState.connectionState,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            )
        }
    }
}

@Preview(name = "Conectado")
@Composable
fun Preview_Onboarding_Connected() {
    OnboardingScreenPreview(
        uiState = OnboardingUiState(
            connectionState = ConnectionState.Connected,
            isButtonEnabled = true
        )
    )
}

@Preview(name = "Conectando")
@Composable
fun Preview_Onboarding_Connecting() {
    OnboardingScreenPreview(
        uiState = OnboardingUiState(
            connectionState = ConnectionState.Connecting,
            isButtonEnabled = false
        )
    )
}

@Preview(name = "Desconectado")
@Composable
fun Preview_Onboarding_Disconnected() {
    OnboardingScreenPreview(
        uiState = OnboardingUiState(
            connectionState = ConnectionState.Disconnected,
            isButtonEnabled = false
        )
    )
}

@Preview(name = "Error de conexión")
@Composable
fun Preview_Onboarding_Error() {
    OnboardingScreenPreview(
        uiState = OnboardingUiState(
            connectionState = ConnectionState.Error("No se pudo conectar al servidor"),
            errorMessage = "No se pudo conectar al servidor",
            isButtonEnabled = false
        )
    )
}