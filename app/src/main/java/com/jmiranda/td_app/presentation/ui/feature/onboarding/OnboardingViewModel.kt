package com.jmiranda.td_app.presentation.ui.feature.onboarding

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import com.jmiranda.td_app.domain.usecase.auth.GetAuthTokenUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetCurrentUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.LogoutUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalUserUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveConnectionStateUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val TAG = "OnboardingViewModel"

class OnboardingViewModel(
    private val connectWebSocketUseCase: ConnectWebSocketUseCase,
    private val observeConnectionStateUseCase: ObserveConnectionStateUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val logOutUseCase: LogoutUserUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val saveLocalUserUseCase: SaveLocalUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    // Usamos Channel para procesar Intents uno a uno
    private val _intents = Channel<OnboardingIntent>(Channel.UNLIMITED)
    private var messageObserverJob: Job? = null

    // Callback to trigger navigation
    private var _onNavigateToMain: (() -> Unit)? = null
    private var _onNavigateToLogin: (() -> Unit)? = null

    init {
        processIntents()
        observeConnectionState()
        setupMessageObserver()
    }

    fun setNavigationCallback(onNavigateToMain: () -> Unit, onNavigateToLogin: () -> Unit) {
        _onNavigateToMain = onNavigateToMain
        _onNavigateToLogin = onNavigateToLogin
    }

    fun handleIntent(intent: OnboardingIntent) {
        _intents.trySend(intent)
    }

    private fun processIntents() {
        viewModelScope.launch {
            _intents.consumeAsFlow().collect { intent ->
                when (intent) {
                    OnboardingIntent.InitializeConnection -> {
                        connectWebSocketUseCase()
                    }

                    OnboardingIntent.RetryConnection -> {
                        _uiState.update {
                            it.copy(
                                errorMessage = null,
                                connectionState = ConnectionState.Connecting
                            )
                        }
                        connectWebSocketUseCase()
                    }

                    is OnboardingIntent.Continue -> {
                        sendRegisterConnectionRequest(intent.token)
                    }
                }
            }
        }
    }

    private fun sendRegisterConnectionRequest(token: String?) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                val token = token ?: run {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No authentication token available"
                        )
                    }
                    _onNavigateToLogin?.invoke()
                    return@launch
                }
                val message = WebSocketMessage.RegisterConnectionRequest(
                    token = token
                )
                val success = sendMessageUseCase(message)
                if (!success) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Failed to send register connection request"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error sending register connection: ${e.message}"
                    )
                }
            }
        }
    }

    private fun observeConnectionState() {
        viewModelScope.launch {
            observeConnectionStateUseCase().collectLatest { domainState ->
                if (domainState is ConnectionState.Error) {
                    Log.d(TAG, "Error while connecting: ${domainState.message}")
                }
                _uiState.update { currentState ->
                    currentState.copy(
                        connectionState = domainState,
                        errorMessage = if (domainState is ConnectionState.Error) "Connection failed: Try again" else null,
                        isButtonEnabled = domainState is ConnectionState.Connected
                    )
                }
            }
        }
    }

    private fun setupMessageObserver() {
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            observeMessagesUseCase().collect { message ->
                when (message) {
                    is WebSocketMessage.RegisterConnectionSuccessResponse -> {
                        _uiState.update { it.copy(isLoading = false) }
                        if (message.status == 200) {
                            val currentUser = getCurrentUserUseCase().firstOrNull()

                            currentUser?.let {
                                val userOffline = currentUser.copy(presence_status = "offline")
                                saveLocalUserUseCase(userOffline)
                            }
                            _onNavigateToMain?.invoke()
                        } else {
                            _uiState.update {
                                it.copy(
                                    errorMessage = "Register connection failed: Status ${message.status}",
                                    isButtonEnabled = true
                                )
                            }
                        }
                    }

                    is WebSocketMessage.InvalidTokenResponse -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Invalid token: ${message.error}",
                                isButtonEnabled = true
                            )
                        }
                        logOutUseCase()
                        _onNavigateToLogin?.invoke()
                    }

                    else -> { /* Ignore other messages */
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        _intents.close() // Cerrar el canal cuando el ViewModel se destruye
    }
}