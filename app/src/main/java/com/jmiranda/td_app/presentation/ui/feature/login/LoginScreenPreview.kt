package com.jmiranda.td_app.presentation.ui.feature.login

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow

// Mock NavHostController for preview
private val mockNavController: NavHostController = mockk(relaxed = true)

// Preview for Connected state
@Preview(showBackground = true, name = "Connected State")
@Composable
fun LoginScreenPreviewConnected() {
    TDAPPTheme {
        LoginScreen(
            navController = mockNavController,
            viewModel = MockLoginViewModel(
                uiState = LoginViewState(
                    connectionState = ConnectionState.Connected,
                    username = "test@example.com",
                    password = "password123",
                    isLoading = false,
                    errorMessage = null,
                    isLoginButtonEnabled = true
                )
            )
        )
    }
}

// Preview for Disconnected state
@Preview(showBackground = true, name = "Disconnected State")
@Composable
fun LoginScreenPreviewDisconnected() {
    TDAPPTheme {
        LoginScreen(
            navController = mockNavController,
            viewModel = MockLoginViewModel(
                uiState = LoginViewState(
                    connectionState = ConnectionState.Disconnected,
                    username = "",
                    password = "",
                    isLoading = false,
                    errorMessage = null,
                    isLoginButtonEnabled = false
                )
            )
        )
    }
}

// Preview for Loading state
@Preview(showBackground = true, name = "Loading State")
@Composable
fun LoginScreenPreviewLoading() {
    TDAPPTheme {
        LoginScreen(
            navController = mockNavController,
            viewModel = MockLoginViewModel(
                uiState = LoginViewState(
                    connectionState = ConnectionState.Connecting,
                    username = "test@example.com",
                    password = "password123",
                    isLoading = true,
                    errorMessage = null,
                    isLoginButtonEnabled = false
                )
            )
        )
    }
}

// Preview for Error state
@Preview(showBackground = true, name = "Error State")
@Composable
fun LoginScreenPreviewError() {
    TDAPPTheme {
        LoginScreen(
            navController = mockNavController,
            viewModel = MockLoginViewModel(
                uiState = LoginViewState(
                    connectionState = ConnectionState.Error("Server unreachable"),
                    username = "test@example.com",
                    password = "password123",
                    isLoading = false,
                    errorMessage = "Authentication failed",
                    isLoginButtonEnabled = false
                )
            )
        )
    }
}

// Mock ViewModel for previews
class MockLoginViewModel(uiState: LoginViewState) : LoginViewModel(
    saveUserLocal = mockk(relaxed = true),
    saveTokenLocal = mockk(relaxed = true),
    observeConnectionStateUseCase = mockk(relaxed = true),
    observeMessagesUseCase = mockk(relaxed = true),
    isConnectedUseCase = mockk(relaxed = true),
    sendMessageUseCase = mockk(relaxed = true),
    connectWebSocketUseCase = mockk(relaxed = true),
    disconnectWebSocketUseCase = mockk(relaxed = true)
) {
    override val uiState = MutableStateFlow(uiState).asStateFlow()
    override val effect: Flow<LoginEffect> = emptyFlow()
    override fun processIntent(intent: LoginIntent) {
        // No-op for preview
    }
}