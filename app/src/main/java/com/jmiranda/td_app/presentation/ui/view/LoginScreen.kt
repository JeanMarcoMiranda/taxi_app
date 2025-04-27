package com.jmiranda.td_app.presentation.ui.view

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.jmiranda.td_app.R
import com.jmiranda.td_app.presentation.navigation.Dashboard
import com.jmiranda.td_app.presentation.ui.intent.LoginEffect
import com.jmiranda.td_app.presentation.ui.intent.LoginIntent
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme
import com.jmiranda.td_app.presentation.ui.viewmodel.LoginViewModel
import org.koin.compose.viewmodel.koinViewModel

// -------- Pantalla Principal --------
@Composable
fun LoginScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val viewModel: LoginViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    val effectFlow = viewModel.effect

    val context = LocalContext.current

    // Escuchar efectos one-shot
    LaunchedEffect(Unit) {
        effectFlow.collect { effect ->
            when (effect) {
                is LoginEffect.NavigateToDashboard -> {
                    navController.navigate(Dashboard) {
                        popUpTo("login") { inclusive = true }
                    }
                }

                is LoginEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LoginScreenContent(
        username = state.username,
        password = state.password,
        isLoading = state.isLoading,
        error = state.error,
        connectionMessage = state.connectionMessage,
        connectionInProgress = state.connectionInProgress,
        passwordVisible = state.isPasswordVisible,
        onUsernameChange = { viewModel.processIntent(LoginIntent.UpdateUsername(it)) },
        onPasswordChange = { viewModel.processIntent(LoginIntent.UpdatePassword(it)) },
        onTogglePasswordVisibility = { viewModel.processIntent(LoginIntent.TogglePasswordVisibility) },
        onLoginClick = { viewModel.processIntent(LoginIntent.SubmitLogin) },
        modifier = modifier
    )
}

// -------- Composable de Contenido --------
@Composable
fun LoginScreenContent(
    username: String,
    password: String,
    isLoading: Boolean,
    error: String?,
    connectionMessage: String?,
    connectionInProgress: Boolean,
    passwordVisible: Boolean,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(48.dp))

            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChange,
                label = { Text(stringResource(R.string.login_username_label)) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                isError = error != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.login_password_label)) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = onTogglePasswordVisibility) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña"
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isError = error != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            if (connectionMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = connectionMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onLoginClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading && !connectionInProgress
            ) {
                if (isLoading || connectionInProgress) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(stringResource(R.string.login_button))
                }
            }
        }
    }
}

// -------- Previews --------
@Preview(showBackground = true, name = "Login - Default")
@Composable
fun LoginScreenPreview_Default() {
    TDAPPTheme {
        LoginScreenContent(
            username = "",
            password = "",
            isLoading = false,
            connectionInProgress = false,
            connectionMessage = null,
            error = null,
            passwordVisible = false,
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Loading")
@Composable
fun LoginScreenPreview_Loading() {
    TDAPPTheme {
        LoginScreenContent(
            username = "usuario",
            password = "contraseña",
            isLoading = true,
            connectionInProgress = false,
            connectionMessage = null,
            error = null,
            passwordVisible = false,
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Error")
@Composable
fun LoginScreenPreview_Error() {
    TDAPPTheme {
        LoginScreenContent(
            username = "usuario",
            password = "contraseña",
            isLoading = false,
            connectionInProgress = false,
            connectionMessage = null,
            error = "Usuario o contraseña incorrectos",
            passwordVisible = false,
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Disconnected")
@Composable
fun LoginScreenPreview_Disconnected() {
    TDAPPTheme {
        LoginScreenContent(
            username = "usuario",
            password = "contraseña",
            isLoading = false,
            connectionInProgress = false,
            connectionMessage = null,
            error = "No se pudo conectar al servidor",
            passwordVisible = false,
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Connecting")
@Composable
fun LoginScreenPreview_Connecting() {
    TDAPPTheme {
        LoginScreenContent(
            username = "usuario",
            password = "contraseña",
            isLoading = false,
            connectionInProgress = true,
            connectionMessage = "Conectando al servidor...",
            error = null,
            passwordVisible = false,
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {}
        )
    }
}
