package com.jmiranda.td_app.presentation.ui.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalTokenUseCase
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalUserUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.DisconnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.IsConnectedUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveConnectionStateUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

open class LoginViewModel(
    private val saveUserLocal: SaveLocalUserUseCase,
    private val saveTokenLocal: SaveLocalTokenUseCase,
    private val observeConnectionStateUseCase: ObserveConnectionStateUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val isConnectedUseCase: IsConnectedUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val connectWebSocketUseCase: ConnectWebSocketUseCase,
    private val disconnectWebSocketUseCase: DisconnectWebSocketUseCase // Añadido para mejor manejo de recursos
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginViewState())
    open val uiState: StateFlow<LoginViewState> = _uiState.asStateFlow()

    private val _effect = Channel<LoginEffect>(Channel.BUFFERED)
    open val effect: Flow<LoginEffect> = _effect.receiveAsFlow()

    private var connectionJob: Job? = null
    private var messageObserverJob: Job? = null

    init {
        setupConnectionObserver()
        setupMessageObserver()
    }

    private fun setupConnectionObserver() {
        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            observeConnectionStateUseCase().collect { connectionState ->
                _uiState.update { state ->
                    state.copy(
                        connectionState = connectionState,
                        errorMessage = if (connectionState is ConnectionState.Error) {
                            connectionState.message
                        } else {
                            null
                        },
                        isLoginButtonEnabled = state.username.isNotBlank() &&
                                state.password.isNotBlank() &&
                                connectionState is ConnectionState.Connected,
                        isLoading = state.isLoading && connectionState !is ConnectionState.Error
                    )
                }

                // Notificar al usuario sobre cambios en el estado de conexión
                when (connectionState) {
                    is ConnectionState.Connected -> {
                        _effect.send(LoginEffect.ShowToast("Conectado al servidor"))
                    }
                    is ConnectionState.Disconnected -> {
                        if (_uiState.value.isLoading) {
                            _uiState.update { it.copy(isLoading = false) }
                        }
                    }
                    is ConnectionState.Error -> {
                        _effect.send(LoginEffect.ShowErrorToast("Error de conexión: ${connectionState.message}"))
                        _uiState.update { it.copy(isLoading = false) }
                    }
                    else -> {} // No hacer nada para otros estados
                }
            }
        }
    }

    private fun setupMessageObserver() {
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            observeMessagesUseCase().collect { message ->
                when (message) {
                    is WebSocketMessage.SignInResponse -> {
                        _uiState.update { it.copy(isLoading = false) }

                        if (message.status == 200) {
                            // Guardar token para uso futuro (podría usar un TokenRepository)
                            val token = message.data.token
                            val user = message.data.user

                            saveUserLocal(user)
                            saveTokenLocal(token)

                            _effect.send(LoginEffect.NavigateToDashboard)
                        } else {

                            val errorMsg = "Error de autenticación"
                            _uiState.update {
                                it.copy(
                                    errorMessage = errorMsg,
                                    isLoginButtonEnabled = it.username.isNotBlank() && it.password.isNotBlank()
                                )
                            }
                            _effect.send(LoginEffect.ShowErrorToast(errorMsg))
                        }
                    }
                    is WebSocketMessage.InvalidCredentialsResponse -> {
                        _effect.send(LoginEffect.ShowErrorToast("Error: ${message.error}"))
                        _uiState.update { it.copy(isLoading = false) }
                    }
                    is WebSocketMessage.GenericResponse -> {
                        if (message.status != 200) {
                            _effect.send(LoginEffect.ShowErrorToast("Error: ${message.error}"))
                            _uiState.update { it.copy(isLoading = false) }
                        }
                    }
                    else -> { /* Ignorar otros tipos de mensajes */ }
                }
            }
        }
    }

    open fun processIntent(intent: LoginIntent) {
        when (intent) {
            is LoginIntent.InitializeConnection -> initializeConnection()
            is LoginIntent.UpdateUsername -> updateUsername(intent.username)
            is LoginIntent.UpdatePassword -> updatePassword(intent.password)
            is LoginIntent.SubmitLogin -> submitLogin()
            is LoginIntent.RetryConnection -> retryConnection()
        }
    }

    private fun initializeConnection() {
        if (isConnectedUseCase()) {
            _uiState.update { it.copy(isLoginButtonEnabled = it.username.isNotBlank() && it.password.isNotBlank()) }
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                connectWebSocketUseCase()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No se pudo conectar: ${e.message}",
                        isLoginButtonEnabled = false
                    )
                }
                _effect.send(LoginEffect.ShowErrorToast("Error de conexión: ${e.message}"))
            }
        }
    }

    private fun updateUsername(username: String) {
        _uiState.update { state ->
            state.copy(
                username = username,
                isLoginButtonEnabled = username.isNotBlank() &&
                        state.password.isNotBlank() &&
                        state.connectionState is ConnectionState.Connected,
                errorMessage = null
            )
        }
    }

    private fun updatePassword(password: String) {
        _uiState.update { state ->
            state.copy(
                password = password,
                isLoginButtonEnabled = state.username.isNotBlank() &&
                        password.isNotBlank() &&
                        state.connectionState is ConnectionState.Connected,
                errorMessage = null
            )
        }
    }

    private fun submitLogin() {
        val username = _uiState.value.username
        val password = _uiState.value.password

        if (username.isBlank() || password.isBlank()) {
            _effect.trySend(LoginEffect.ShowErrorToast("Usuario y contraseña son requeridos"))
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val signInRequest = WebSocketMessage.SignInRequest(
                    login = username,
                    password = password
                )

                val success = sendMessageUseCase(signInRequest)

                if (!success) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al enviar solicitud de inicio de sesión",
                            isLoginButtonEnabled = it.username.isNotBlank() && it.password.isNotBlank()
                        )
                    }
                    _effect.send(LoginEffect.ShowErrorToast("Error al enviar solicitud de inicio de sesión"))
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error de inicio de sesión: ${e.message}",
                        isLoginButtonEnabled = it.username.isNotBlank() && it.password.isNotBlank()
                    )
                }
                _effect.send(LoginEffect.ShowErrorToast("Error de inicio de sesión: ${e.message}"))
            }
        }
    }

    private fun retryConnection() {
        _uiState.update { it.copy(errorMessage = null, isLoading = false) }
        initializeConnection()
    }

    override fun onCleared() {
        viewModelScope.launch {
            disconnectWebSocketUseCase()
        }
        super.onCleared()
    }
}