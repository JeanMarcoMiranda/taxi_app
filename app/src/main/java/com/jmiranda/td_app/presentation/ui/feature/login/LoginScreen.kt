package com.jmiranda.td_app.presentation.ui.feature.login

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import com.jmiranda.td_app.domain.usecase.websocket.ConnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.DisconnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.IsConnectedUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveConnectionStateUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import com.jmiranda.td_app.presentation.navigation.Dashboard
import com.jmiranda.td_app.presentation.navigation.Login
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.layout.*

@Composable
fun LoginScreen(
    navController: NavHostController,
    viewModel: LoginViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPassword by remember { mutableStateOf(false) }

    // Handle effects (e.g., navigation, toasts)
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is LoginEffect.NavigateToDashboard -> {
                    navController.navigate(Dashboard) {
                        popUpTo(Login) { inclusive = true }
                    }
                }
                is LoginEffect.ShowErrorToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is LoginEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.processIntent(LoginIntent.InitializeConnection)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding() // Adjusts for keyboard
            .systemBarsPadding(), // Adds padding for system bars
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp), // Increased padding for better spacing
            verticalArrangement = Arrangement.Center, // Center the content vertically
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            HeaderSection(uiState.connectionState)

            Spacer(modifier = Modifier.height(32.dp)) // Increased spacing for hierarchy

            // Login Form
            LoginForm(
                uiState = uiState,
                showPassword = showPassword,
                onShowPasswordToggle = { showPassword = !showPassword },
                onUsernameChange = { viewModel.processIntent(LoginIntent.UpdateUsername(it)) },
                onPasswordChange = { viewModel.processIntent(LoginIntent.UpdatePassword(it)) },
                onSubmit = { viewModel.processIntent(LoginIntent.SubmitLogin) },
                onRetryConnection = { viewModel.processIntent(LoginIntent.RetryConnection) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Footer
            ConnectionStatusFooter(
                connectionState = uiState.connectionState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp) // Ensure space at the bottom
            )
        }
    }
}

@Composable
fun HeaderSection(connectionState: ConnectionState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "App Logo",
            modifier = Modifier.size(48.dp), // Slightly larger for prominence
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Vehicle Tracker",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        AnimatedVisibility(visible = connectionState is ConnectionState.Connected) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color.Green, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Conectado",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LoginForm(
    uiState: LoginViewState,
    showPassword: Boolean,
    onShowPasswordToggle: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onRetryConnection: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Iniciar Sesión",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.username,
                onValueChange = onUsernameChange,
                label = { Text("Usuario") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(12.dp),
                enabled = !uiState.isLoading && uiState.connectionState is ConnectionState.Connected,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                label = { Text("Contraseña") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    IconButton(onClick = onShowPasswordToggle) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(12.dp),
                enabled = !uiState.isLoading && uiState.connectionState is ConnectionState.Connected,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                )
            )

            AnimatedVisibility(
                visible = uiState.errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = uiState.errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onSubmit,
                enabled = uiState.isLoginButtonEnabled && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        "Ingresar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            if (uiState.connectionState !is ConnectionState.Connected &&
                uiState.connectionState !is ConnectionState.Connecting) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onRetryConnection,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Reintentar",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun ConnectionStatusFooter(
    connectionState: ConnectionState,
    modifier: Modifier = Modifier
) {
    val (statusText, textColor) = when (connectionState) {
        is ConnectionState.Connected -> "Servidor: Online" to MaterialTheme.colorScheme.primary
        is ConnectionState.Connecting -> "Conectando..." to MaterialTheme.colorScheme.onSurfaceVariant
        is ConnectionState.Reconnecting -> "Reconectando..." to MaterialTheme.colorScheme.onSurfaceVariant
        is ConnectionState.Disconnected -> "Servidor: Offline" to MaterialTheme.colorScheme.error
        is ConnectionState.Error -> "Error: ${connectionState.message}" to MaterialTheme.colorScheme.error
    }

    Text(
        text = statusText,
        style = MaterialTheme.typography.bodySmall,
        color = textColor,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

// Función para guardar credenciales de usuario (implementación básica)
private fun saveUserCredentials(context: Context, userId: Int, token: String) {
    val sharedPrefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
    with(sharedPrefs.edit()) {
        putInt("user_id", userId)
        putString("auth_token", token)
        putLong("login_time", System.currentTimeMillis())
        apply()
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    TDAPPTheme {
        // Preview del ViewModel con ConnectionState.Connected
        val previewViewModel = object : LoginViewModel(
            // Implementaciones simuladas
            object : ObserveConnectionStateUseCase(FakeWebSocketRepository()) {
                override fun invoke(): Flow<ConnectionState> = flowOf(ConnectionState.Connected)
            },
            ObserveMessagesUseCase(FakeWebSocketRepository()),
            IsConnectedUseCase(FakeWebSocketRepository()),
            SendMessageUseCase(FakeWebSocketRepository()),
            ConnectWebSocketUseCase(FakeWebSocketRepository()),
            DisconnectWebSocketUseCase(FakeWebSocketRepository())
        ) {}

        LoginScreen(
            navController = rememberNavController(),
            viewModel = previewViewModel
        )
    }
}

// Repositorio falso para preview
private class FakeWebSocketRepository : WebSocketRepository {
    override val connectionState: Flow<ConnectionState> = flowOf(ConnectionState.Connected)
    override val messages: Flow<WebSocketMessage.Message> = emptyFlow()
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override suspend fun sendMessage(message: WebSocketMessage.Message): Boolean = true
    override fun isConnected(): Boolean = true
}