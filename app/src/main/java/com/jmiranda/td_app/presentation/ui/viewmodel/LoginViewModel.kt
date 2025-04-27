package com.jmiranda.td_app.presentation.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.LoginRequestPayload
import com.jmiranda.td_app.domain.usecase.auth.SignInUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectToWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketStatusUseCase
import com.jmiranda.td_app.presentation.ui.intent.LoginEffect
import com.jmiranda.td_app.presentation.ui.intent.LoginIntent
import com.jmiranda.td_app.presentation.ui.intent.LoginViewState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Definición del ViewModel
class LoginViewModel(
    private val signInUseCase: SignInUseCase,
    observeWebSocketStatusUseCase: ObserveWebSocketStatusUseCase,
    private val connectToWebSocketUseCase: ConnectToWebSocketUseCase
) : ViewModel() {

    // --- Estado de la UI de Login ---
    private val _state = MutableStateFlow(LoginViewState())
    val state: StateFlow<LoginViewState> = _state.asStateFlow()

    // --- Login Effects
    private val _effect = Channel<LoginEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    // Opcional: Estado de la conexión si la UI de Login necesita mostrarlo
    private val connectionStatus: StateFlow<ConnectionStatus> = observeWebSocketStatusUseCase()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ConnectionStatus.Disconnected(null, "Initial")
        )

    private val _intentChannel = Channel<LoginIntent>(Channel.UNLIMITED)

    private var pendingLogin = false

    init {
        handleIntents()
        observeConnectionStatus()
    }

    fun processIntent(intent: LoginIntent) {
        _intentChannel.trySend(intent)
    }

    private fun handleIntents() {
        viewModelScope.launch {
            _intentChannel.receiveAsFlow().collect { intent ->
                when (intent) {
                    is LoginIntent.UpdateUsername -> onUsernameChange(intent.username)
                    is LoginIntent.UpdatePassword -> onPasswordChange(intent.password)
                    is LoginIntent.TogglePasswordVisibility -> togglePasswordVisibility()
                    LoginIntent.SubmitLogin -> submitLogin()
                    LoginIntent.ConnectionEstablished -> onConnectionEstablished()
                    is LoginIntent.ConnectionFailed -> onConnectionFailed(intent.reason)
                }
            }
        }
    }

    // --- Métodos para manejar Interacciones de la UI ---
    private fun onUsernameChange(username: String) {
        _state.update { it.copy(username = username, error = null) }
    }

    private fun onPasswordChange(password: String) {
        _state.update { it.copy(password = password, error = null) }
    }

    private fun togglePasswordVisibility() {
        _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    private fun submitLogin() {
        val currentState = _state.value
        if (currentState.username.isBlank() || currentState.password.isBlank()) {
            viewModelScope.launch { _effect.send(LoginEffect.ShowToast("Usuario y contraseña no pueden estar vacíos")) }
            return
        }

        when (val status = connectionStatus.value) {
            is ConnectionStatus.Connected -> {
                performLogin()
            }

            is ConnectionStatus.Disconnected -> {
                _state.update {
                    it.copy(
                        connectionInProgress = true,
                        connectionMessage = "Conectando al servidor..."
                    )
                }
                pendingLogin = true
                connect("ws://192.168.1.33:3000")
            }

            is ConnectionStatus.Connecting -> {
                // Ya está intentando conectar
                _state.update {
                    it.copy(
                        connectionInProgress = true,
                        connectionMessage = "Conectando al servidor..."
                    )
                }
                pendingLogin = true
            }

            is ConnectionStatus.Error -> TODO()
        }
    }

    private fun performLogin() {
        val currentState = _state.value
        _state.update {
            it.copy(
                isLoading = true,
                error = null,
                connectionInProgress = false,
                connectionMessage = null
            )
        }

        viewModelScope.launch {
            try {
                signInUseCase(
                    LoginRequestPayload(
                        login = currentState.username,
                        password = currentState.password
                    )
                )
                _effect.send(LoginEffect.NavigateToDashboard)
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
                _effect.send(LoginEffect.ShowToast("Error de login: ${e.localizedMessage ?: e.message}"))
            }
        }
    }

    private fun onConnectionEstablished() {
        if (pendingLogin) {
            pendingLogin = false
            performLogin()
        }
    }

    private fun onConnectionFailed(reason: String) {
        pendingLogin = false
        _state.update {
            it.copy(
                connectionInProgress = false,
                connectionMessage = null,
                isLoading = false,
                error = reason
            )
        }
    }

    fun connect(url: String) {
        viewModelScope.launch {
            connectToWebSocketUseCase(url)
        }
    }

    private fun observeConnectionStatus() {
        viewModelScope.launch {
            connectionStatus.collect { status ->
                when (status) {
                    is ConnectionStatus.Connected -> processIntent(LoginIntent.ConnectionEstablished)
                    is ConnectionStatus.Disconnected -> processIntent(
                        LoginIntent.ConnectionFailed(
                            status.reason ?: "Error desconocido al conectar"
                        )
                    )

                    else -> {}
                }
            }
        }
    }
}