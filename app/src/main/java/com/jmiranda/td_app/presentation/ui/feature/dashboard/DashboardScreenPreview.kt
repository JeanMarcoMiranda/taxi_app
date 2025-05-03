package com.jmiranda.td_app.presentation.ui.feature.dashboard

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.jmiranda.td_app.domain.model.User
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.CompositionLocalProvider
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme

// Mock dependencies
private val mockDrawerState = mockk<DrawerState>(relaxed = true)

// Mock CompositionLocals
val LocalCurrentUser: ProvidableCompositionLocal<User?> = staticCompositionLocalOf { null }
val LocalAuthToken: ProvidableCompositionLocal<String?> = staticCompositionLocalOf { null }
val LocalIsLoggedIn: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }
val LocalDrawerState: ProvidableCompositionLocal<DrawerState> = staticCompositionLocalOf { DrawerState(DrawerValue.Closed) }

// Mock user for previews
private val mockUser = User(
    id = 1, username = "test@example.com", presence_status = "online",
    name = TODO(),
    lastname = TODO(),
    email = TODO(),
    account_status = TODO(),
    is_admin = TODO(),
    created_at = TODO(),
    make = TODO(),
    model = TODO(),
    color = TODO(),
    plate = TODO(),
    number = TODO(),
    latitude = TODO(),
    longitude = TODO()
)

// Preview for Connected state
@Preview(showBackground = true, name = "Connected State")
@Composable
fun DashboardScreenPreviewConnected() {
    TDAPPTheme {
        CompositionLocalProvider(
            LocalCurrentUser provides mockUser,
            LocalAuthToken provides "mock_token",
            LocalIsLoggedIn provides true,
            LocalDrawerState provides mockDrawerState
        ) {
            DashboardScreen(
                viewModel = MockDashboardViewModel(
                    state = DashboardState(
                        isConnected = true,
                        isLoading = false,
                        errorMessage = null
                    )
                )
            )
        }
    }
}

// Preview for Disconnected state
@Preview(showBackground = true, name = "Disconnected State")
@Composable
fun DashboardScreenPreviewDisconnected() {
    TDAPPTheme {
        CompositionLocalProvider(
            LocalCurrentUser provides mockUser,
            LocalAuthToken provides "mock_token",
            LocalIsLoggedIn provides true,
            LocalDrawerState provides mockDrawerState
        ) {
            DashboardScreen(
                viewModel = MockDashboardViewModel(
                    state = DashboardState(
                        isConnected = false,
                        isLoading = false,
                        errorMessage = null
                    )
                )
            )
        }
    }
}

// Preview for Loading state
@Preview(showBackground = true, name = "Loading State")
@Composable
fun DashboardScreenPreviewLoading() {
    TDAPPTheme {
        CompositionLocalProvider(
            LocalCurrentUser provides mockUser,
            LocalAuthToken provides "mock_token",
            LocalIsLoggedIn provides true,
            LocalDrawerState provides mockDrawerState
        ) {
            DashboardScreen(
                viewModel = MockDashboardViewModel(
                    state = DashboardState(
                        isConnected = false,
                        isLoading = true,
                        errorMessage = null
                    )
                )
            )
        }
    }
}

// Preview for Error state
@Preview(showBackground = true, name = "Error State")
@Composable
fun DashboardScreenPreviewError() {
    TDAPPTheme {
        CompositionLocalProvider(
            LocalCurrentUser provides mockUser,
            LocalAuthToken provides "mock_token",
            LocalIsLoggedIn provides true,
            LocalDrawerState provides mockDrawerState
        ) {
            DashboardScreen(
                viewModel = MockDashboardViewModel(
                    state = DashboardState(
                        isConnected = false,
                        isLoading = false,
                        errorMessage = "Connection failed"
                    )
                )
            )
        }
    }
}

// Mock ViewModel for previews
class MockDashboardViewModel(state: DashboardState) : DashboardViewModel(
    observeConnectionStateUseCase = mockk(relaxed = true),
    observeMessagesUseCase = mockk(relaxed = true),
    isConnectedUseCase = mockk(relaxed = true),
    sendMessageUseCase = mockk(relaxed = true),
    saveLocalUser = mockk(relaxed = true)
) {
    override val state = MutableStateFlow(state).asStateFlow()
    override val effect: Flow<DashboardEffect> = emptyFlow()
    override fun handleIntent(intent: DashboardIntent) {
        // No-op for preview
    }
}