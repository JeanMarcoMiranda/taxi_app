package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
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

class ServiceHistoryViewModel(
    private val observeConnectionStateUseCase: ObserveConnectionStateUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val isConnectedUseCase: IsConnectedUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ServiceHistoryState())
    val state: StateFlow<ServiceHistoryState> = _state.asStateFlow()

    private val _effect = Channel<ServiceHistoryEffect>(Channel.BUFFERED)
    val effect: Flow<ServiceHistoryEffect> = _effect.receiveAsFlow()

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
                _state.update { state ->
                    state.copy(
                        isConnected = connectionState is ConnectionState.Connected,
                        isLoading = state.isLoading && connectionState !is ConnectionState.Error,
                        errorMessage = if (connectionState is ConnectionState.Error) {
                            connectionState.message
                        } else {
                            null
                        }
                    )
                }

                when (connectionState) {
                    is ConnectionState.Connected -> {
                        _effect.send(ServiceHistoryEffect.ShowToast("Connected to server"))
                    }
                    is ConnectionState.Disconnected -> {
                        if (_state.value.isLoading) {
                            _state.update { it.copy(isLoading = false) }
                        }
                        _effect.send(ServiceHistoryEffect.ShowErrorToast("Disconnected from server"))
                    }
                    is ConnectionState.Error -> {
                        _effect.send(ServiceHistoryEffect.ShowErrorToast("Connection error: ${connectionState.message}"))
                        _state.update { it.copy(isLoading = false) }
                    }
                    else -> {} // No action for Connecting/Reconnecting
                }
            }
        }
    }

    private fun setupMessageObserver() {
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            observeMessagesUseCase().collect { message ->
                when (message) {
                    is WebSocketMessage.ServiceHistoryResponse -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                serviceHistory = message.data.message,
                                errorMessage = if (message.status != 200) "Error fetching service history" else null
                            )
                        }
                        if (message.status == 200) {
                            _effect.send(ServiceHistoryEffect.ShowToast("Service history loaded"))
                        } else {
                            _effect.send(ServiceHistoryEffect.ShowErrorToast("Error fetching service history"))
                        }
                    }
                    is WebSocketMessage.GenericResponse -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = if (message.status != 200) message.error ?: "Error fetching service history" else null
                            )
                        }
                        if (message.status != 200) {
                            _effect.send(ServiceHistoryEffect.ShowErrorToast(message.error ?: "Error fetching service history"))
                        }
                    }
                    else -> { /* Ignore other messages */ }
                }
            }
        }
    }

    fun handleIntent(intent: ServiceHistoryIntent) {
        when (intent) {
            is ServiceHistoryIntent.RefreshServiceHistory -> {
                fetchServiceHistory(intent.userId, intent.token)
            }
        }
    }

    private fun fetchServiceHistory(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Unauthenticated user"
                )
            }
            viewModelScope.launch {
                _effect.send(ServiceHistoryEffect.ShowErrorToast("Unauthenticated user"))
            }
            return
        }

        if (!isConnectedUseCase()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "No connection to server"
                )
            }
            viewModelScope.launch {
                _effect.send(ServiceHistoryEffect.ShowErrorToast("No connection to server"))
            }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.ServiceHistoryRequest(
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (!success) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error sending service history request"
                        )
                    }
                    _effect.send(ServiceHistoryEffect.ShowErrorToast("Error sending service history request"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error fetching service history: ${e.message}"
                    )
                }
                _effect.send(ServiceHistoryEffect.ShowErrorToast("Error fetching service history: ${e.message}"))
            }
        }
    }

    override fun onCleared() {
        connectionJob?.cancel()
        messageObserverJob?.cancel()
        super.onCleared()
    }
}