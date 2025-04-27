package com.jmiranda.td_app.presentation.ui.view

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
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
import com.jmiranda.td_app.presentation.ui.intent.LoginStatus
import com.jmiranda.td_app.presentation.ui.intent.LoginViewState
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
        state = state,
        onUsernameChange = { viewModel.processIntent(LoginIntent.UpdateUsername(it)) },
        onPasswordChange = { viewModel.processIntent(LoginIntent.UpdatePassword(it)) },
        onTogglePasswordVisibility = { viewModel.processIntent(LoginIntent.TogglePasswordVisibility) },
        onLoginClick = { viewModel.processIntent(LoginIntent.SubmitLogin) },
        onResetStatus = { viewModel.processIntent(LoginIntent.ResetStatus) },
        modifier = modifier
    )
}

// -------- Composable de Contenido --------
@Composable
fun LoginScreenContent(
    state: LoginViewState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    onResetStatus: () -> Unit,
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
                value = state.username,
                onValueChange = onUsernameChange,
                label = { Text(stringResource(R.string.login_username_label)) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                isError = state.status == LoginStatus.Error,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.login_password_label)) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = onTogglePasswordVisibility) {
                        Icon(
                            imageVector = if (state.isPasswordVisible) Icons.Default.Visibility
                            else Icons.Default.VisibilityOff,
                            contentDescription = if (state.isPasswordVisible) "Ocultar contraseña"
                            else "Mostrar contraseña"
                        )
                    }
                },
                visualTransformation = if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isError = state.status == LoginStatus.Error,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            // Área para mensajes de estado o error
            AnimatedVisibility(
                visible = state.message != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                state.message?.let { message ->
                    Spacer(modifier = Modifier.height(16.dp))

                    val messageColor = when(state.status) {
                        LoginStatus.Error -> MaterialTheme.colorScheme.error
                        LoginStatus.Success -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    }

                    // Card con mensaje
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable(
                                enabled = state.status == LoginStatus.Error,
                                onClick = onResetStatus
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = when(state.status) {
                                LoginStatus.Error -> MaterialTheme.colorScheme.errorContainer
                                LoginStatus.Success -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = when(state.status) {
                                LoginStatus.Error -> Icons.Default.Error
                                LoginStatus.Success -> Icons.Default.CheckCircle
                                LoginStatus.Connecting -> Icons.Default.Sync
                                LoginStatus.Authenticating -> Icons.Default.Lock
                                else -> Icons.Default.Info
                            }

                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = messageColor
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = message,
                                color = messageColor,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            if (state.status == LoginStatus.Error) {
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Borrar mensaje",
                                    tint = messageColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onLoginClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.status != LoginStatus.Connecting &&
                        state.status != LoginStatus.Authenticating &&
                        state.status != LoginStatus.Success
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mostrar progreso circular si estamos en proceso de conexión o autenticación
                    if (state.status == LoginStatus.Connecting || state.status == LoginStatus.Authenticating) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    // Texto del botón según estado
                    Text(
                        text = when(state.status) {
                            LoginStatus.Connecting -> "Conectando..."
                            LoginStatus.Authenticating -> "Autenticando..."
                            LoginStatus.Success -> "¡Éxito!"
                            else -> stringResource(R.string.login_button)
                        }
                    )
                }
            }

            // Mostrar indicación si es apropiado
            if (state.status == LoginStatus.Success) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Redirigiendo al dashboard...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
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
            state = LoginViewState(
                username = "",
                password = "",
                status = LoginStatus.Idle,
                message = null,
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Connecting")
@Composable
fun LoginScreenPreview_Connecting() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Connecting,
                message = "Conectando al servidor...",
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Connected")
@Composable
fun LoginScreenPreview_Connected() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Connected,
                message = "Conexión establecida",
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Authenticating")
@Composable
fun LoginScreenPreview_Authenticating() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Authenticating,
                message = "Verificando credenciales...",
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Success")
@Composable
fun LoginScreenPreview_Success() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Success,
                message = "¡Inicio de sesión exitoso!",
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Error")
@Composable
fun LoginScreenPreview_Error() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Error,
                message = "Usuario o contraseña incorrectos",
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Connection Error")
@Composable
fun LoginScreenPreview_ConnectionError() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Error,
                message = "No se pudo conectar al servidor",
                isPasswordVisible = false
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Password Visible")
@Composable
fun LoginScreenPreview_PasswordVisible() {
    TDAPPTheme {
        LoginScreenContent(
            state = LoginViewState(
                username = "usuario",
                password = "contraseña",
                status = LoginStatus.Idle,
                message = null,
                isPasswordVisible = true
            ),
            onUsernameChange = {},
            onPasswordChange = {},
            onLoginClick = {},
            onTogglePasswordVisibility = {},
            onResetStatus = {}
        )
    }
}