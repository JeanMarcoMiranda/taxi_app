package com.jmiranda.td_app.presentation.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.LoginRequestPayload
import com.jmiranda.td_app.domain.model.WebSocketLoginResponseWrapper
import com.jmiranda.td_app.domain.usecase.auth.SignInUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectToWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketStatusUseCase
import com.jmiranda.td_app.presentation.ui.intent.LoginEffect
import com.jmiranda.td_app.presentation.ui.intent.LoginIntent
import com.jmiranda.td_app.presentation.ui.intent.LoginStatus
import com.jmiranda.td_app.presentation.ui.intent.LoginViewState
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json

// Definición del ViewModel
class LoginViewModel(
    private val signInUseCase: SignInUseCase,
    private val observeMessagesUseCase: ObserveWebSocketMessagesUseCase,
    private val observeStatusUseCase: ObserveWebSocketStatusUseCase,
    private val connectToWebSocketUseCase: ConnectToWebSocketUseCase
) : ViewModel() {

    // Estado unificado de la UI de Login
    private val _state = MutableStateFlow(LoginViewState())
    val state: StateFlow<LoginViewState> = _state.asStateFlow()

    // Canal para efectos secundarios (navegación, toasts)
    private val _effect = Channel<LoginEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    // JSON para parseo de mensajes
    private val json = Json { ignoreUnknownKeys = true }

    // Canal de intents del usuario
    private val _intentChannel = Channel<LoginIntent>(Channel.UNLIMITED)

    // Constantes para la URL de conexión y timeouts
    private val WS_URL = "ws://192.168.1.33:3000"
    private val LOGIN_TIMEOUT_MS = 10_000L

    init {
        handleIntents()
        observeConnectionStatus()
        observeWebSocketMessages()
    }

    fun processIntent(intent: LoginIntent) {
        _intentChannel.trySend(intent)
    }

    private fun handleIntents() {
        viewModelScope.launch {
            _intentChannel.receiveAsFlow().collect { intent ->
                when (intent) {
                    is LoginIntent.UpdateUsername -> updateUsername(intent.username)
                    is LoginIntent.UpdatePassword -> updatePassword(intent.password)
                    is LoginIntent.TogglePasswordVisibility -> togglePasswordVisibility()
                    is LoginIntent.SubmitLogin -> handleLoginSubmit()
                    is LoginIntent.ResetStatus -> resetStatus()
                }
            }
        }
    }

    private fun updateUsername(username: String) {
        _state.update {
            it.copy(
                username = username,
                // Solo reinicia errores si estábamos en estado de error
                status = if (it.status == LoginStatus.Error) LoginStatus.Idle else it.status,
                message = if (it.status == LoginStatus.Error) null else it.message
            )
        }
    }

    private fun updatePassword(password: String) {
        _state.update {
            it.copy(
                password = password,
                // Solo reinicia errores si estábamos en estado de error
                status = if (it.status == LoginStatus.Error) LoginStatus.Idle else it.status,
                message = if (it.status == LoginStatus.Error) null else it.message
            )
        }
    }

    private fun togglePasswordVisibility() {
        _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    private fun resetStatus() {
        _state.update {
            it.copy(
                status = LoginStatus.Idle,
                message = null
            )
        }
    }

    private fun handleLoginSubmit() {
        val currentState = _state.value

        // Validación básica
        if (currentState.username.isBlank() || currentState.password.isBlank()) {
            _state.update {
                it.copy(
                    status = LoginStatus.Error,
                    message = "Usuario y contraseña no pueden estar vacíos"
                )
            }
            return
        }

        // Intentar conectar si no lo estamos ya
        when (currentState.status) {
            // Si estamos en Idle o Error, comenzamos el proceso
            LoginStatus.Idle, LoginStatus.Error -> startConnectionProcess()

            // Si ya estamos conectados, iniciamos directamente la autenticación
            LoginStatus.Connected -> authenticateUser()

            // En estos estados no hacemos nada para evitar dobles solicitudes
            LoginStatus.Connecting, LoginStatus.Authenticating, LoginStatus.Success -> {
                // Opcional: mostrar toast indicando que ya hay una operación en curso
                viewModelScope.launch {
                    _effect.send(LoginEffect.ShowToast("Ya hay una operación en curso"))
                }
            }
        }
    }

    private fun startConnectionProcess() {
        _state.update {
            it.copy(
                status = LoginStatus.Connecting,
                message = "Conectando al servidor..."
            )
        }

        viewModelScope.launch {
            try {
                connectToWebSocketUseCase(WS_URL)
                // La respuesta real será manejada por observeConnectionStatus()
            } catch (e: Exception) {
                handleConnectionError(e)
            }
        }
    }

    private fun authenticateUser() {
        val currentState = _state.value

        _state.update {
            it.copy(
                status = LoginStatus.Authenticating,
                message = "Verificando credenciales..."
            )
        }

        viewModelScope.launch {
            try {
                withTimeout(LOGIN_TIMEOUT_MS) {
                    signInUseCase(
                        LoginRequestPayload(
                            login = currentState.username,
                            password = currentState.password
                        )
                    )
                    Log.d("LoginViewModel", "Solicitud de login enviada, esperando respuesta...")
                }
            } catch (e: TimeoutCancellationException) {
                handleAuthenticationError("Tiempo de espera agotado. Intenta de nuevo.")
            } catch (e: Exception) {
                handleAuthenticationError("Error al enviar solicitud: ${e.localizedMessage ?: e.message}")
            }
        }
    }

    private fun handleConnectionError(error: Throwable) {
        _state.update {
            it.copy(
                status = LoginStatus.Error,
                message = "Error de conexión: ${error.localizedMessage ?: error.message ?: "Error desconocido"}"
            )
        }
    }

    private fun handleAuthenticationError(errorMessage: String) {
        _state.update {
            it.copy(
                status = LoginStatus.Error,
                message = errorMessage
            )
        }
    }

    private fun observeConnectionStatus() {
        viewModelScope.launch {
            observeStatusUseCase().collect { status ->
                when (status) {
                    is ConnectionStatus.Connected -> {
                        _state.update {
                            it.copy(
                                status = LoginStatus.Connected,
                                message = "Conexión establecida"
                            )
                        }

                        // Si estábamos en proceso de login, continuamos con la autenticación
                        if (_state.value.status == LoginStatus.Connecting) {
                            authenticateUser()
                        }
                    }

                    is ConnectionStatus.Disconnected -> {
                        // Ignoramos el estado inicial
                        if (status.reason != "Initial") {
                            _state.update {
                                it.copy(
                                    status = LoginStatus.Error,
                                    message = "Desconectado: ${status.reason ?: "Razón desconocida"}"
                                )
                            }
                        }
                    }

                    is ConnectionStatus.Connecting -> {
                        // Este estado ya está manejado por nuestro flujo interno
                    }

                    is ConnectionStatus.Error -> {
                        _state.update {
                            it.copy(
                                status = LoginStatus.Error,
                                message = "Error de conexión: ${status.cause.message ?: "Error desconocido"}"
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeWebSocketMessages() {
        viewModelScope.launch {
            observeMessagesUseCase().collect { message ->
                Log.d("LoginViewModel", "Mensaje WS recibido: ${message.text}")

                // Solo procesamos mensajes si estamos en estado de autenticación
                if (_state.value.status == LoginStatus.Authenticating) {
                    try {
                        val loginResponse = json.decodeFromString<WebSocketLoginResponseWrapper>(message.text)
                        Log.d("LoginViewModel", "Respuesta login: $loginResponse")

                        if (loginResponse.status == 200) {
                            _state.update {
                                it.copy(
                                    status = LoginStatus.Success,
                                    message = "¡Inicio de sesión exitoso!"
                                )
                            }
                            _effect.send(LoginEffect.NavigateToDashboard)
                        } else {
                            _state.update {
                                it.copy(
                                    status = LoginStatus.Error,
                                    message = loginResponse.error ?: "Credenciales inválidas"
                                )
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("LoginViewModel", "Error al parsear mensaje: ${e.message}", e)
                        _state.update {
                            it.copy(
                                status = LoginStatus.Error,
                                message = "Respuesta del servidor inválida"
                            )
                        }
                    }
                }
            }
        }
    }
}