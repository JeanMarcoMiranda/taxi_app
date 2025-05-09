package com.jmiranda.td_app.presentation.ui.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalUserUseCase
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

open class DashboardViewModel(
    private val observeConnectionStateUseCase: ObserveConnectionStateUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val isConnectedUseCase: IsConnectedUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val saveLocalUser: SaveLocalUserUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    open val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val _effect = Channel<DashboardEffect>(Channel.BUFFERED)
    open val effect: Flow<DashboardEffect> = _effect.receiveAsFlow()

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
                        isConnected = state.isConnected && connectionState is ConnectionState.Connected,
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
                        _effect.send(DashboardEffect.ShowToast("Conectado al servidor"))
                    }

                    is ConnectionState.Disconnected -> {
                        if (_state.value.isLoading) {
                            _state.update { it.copy(isLoading = false) }
                        }
                        _effect.send(DashboardEffect.ShowErrorToast("Desconectado del servidor"))
                    }

                    is ConnectionState.Error -> {
                        _effect.send(DashboardEffect.ShowErrorToast("Error de conexión: ${connectionState.message}"))
                        _state.update { it.copy(isLoading = false) }
                    }

                    else -> {} // No hacer nada para Connecting/Reconnecting
                }
            }
        }
    }

    private fun setupMessageObserver() {
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            observeMessagesUseCase().collect { message ->
                when (message) {
                    is WebSocketMessage.UserService -> {
                        _state.update { it.copy(userService = message, serviceStage = "pending") }
                        _effect.send(DashboardEffect.ShowServiceBottomSheet(message))
                    }

                    is WebSocketMessage.ConnectionResponse -> {
                        _state.update { it.copy(isLoading = false) }
                        if (message.status == 200) {
                            val updatedUser = message.data.message
                            val newStage = updatedUser.presence_status
                            _state.update { it.copy(serviceStage = newStage) }

                            when (newStage) {
                                "online" -> {
                                    saveLocalUser(updatedUser)
                                    _effect.send(DashboardEffect.ShowToast("Usuario en estado online"))
                                }

                                "offline" -> {
                                    saveLocalUser(updatedUser)
                                    _effect.send(DashboardEffect.ShowToast("Usuario en estado offline"))
                                }

                                "topickup" -> _effect.send(DashboardEffect.ActionConfirmed("Dirigiéndose a la ubicación de recogida"))
                                "waiting" -> _effect.send(DashboardEffect.ActionConfirmed("Esperando al usuario"))
                                "todropoff" -> _effect.send(DashboardEffect.ActionConfirmed("En servicio"))
                            }
                        } else {
                            val errorMsg = "Usuario no se pudo conectar o desconectar"
                            _state.update {
                                it.copy(
                                    errorMessage = errorMsg,
                                    isLoading = false
                                )
                            }
                            _effect.send(DashboardEffect.ShowErrorToast(errorMsg))
                        }
                    }

                    is WebSocketMessage.ServiceResponse -> {
                        _state.update { it.copy(isLoading = false) }
                        if (message.status == 200) {
                            _state.update { it.copy(serviceStage = "topickup") }
                            _effect.send(DashboardEffect.ActionConfirmed("Dirigiéndose a la ubicación de recogida"))
                        }
                    }

                    is WebSocketMessage.GenericResponse -> {
                        _state.update { it.copy(isLoading = false) }
                        if (message.status == 200) {
                            _effect.send(DashboardEffect.ShowToast("Estado actualizado correctamente"))
                        } else {
                            val errorMsg = message.error ?: "Error al actualizar estado"
                            _state.update {
                                it.copy(
                                    errorMessage = errorMsg,
                                    isLoading = false
                                )
                            }
                            _effect.send(DashboardEffect.ShowErrorToast(errorMsg))
                        }
                    }

                    else -> { /* Ignorar otros mensajes */
                    }
                }
            }
        }
    }

    open fun handleIntent(intent: DashboardIntent) {
        when (intent) {
            is DashboardIntent.GoOnline -> goOnline(userId = intent.userId, token = intent.token)
            is DashboardIntent.GoOffline -> goOffline(userId = intent.userId, token = intent.token)
            is DashboardIntent.AcceptService -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("Aceptar servicio") {
                        acceptService(intent.serviceId, intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.DeclineService -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("Declinar servicio") {
                        declineService(intent.serviceId, intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.ArrivedToPickup -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("Confirmar llegada") {
                        arrivedToPickup(intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.ConfirmPickup -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("Confirmar recogida") {
                        confirmPickup(intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.CompleteService -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("Completar servicio") {
                        completeService(intent.userId, intent.token)
                    })
                }
            }
        }
    }

    private fun goOnline(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Usuario no autenticado"
                )
            }
            viewModelScope.launch {
                _effect.send(DashboardEffect.ShowErrorToast("Usuario no autenticado"))
            }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.UserOnlineRequest(
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (!success) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al enviar solicitud de conexión"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error al enviar solicitud de conexión"))
                } else {
                    _state.update { it.copy(isConnected = true) }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al conectarse: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error al conectarse: ${e.message}"))
            }
        }
    }

    private fun goOffline(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Usuario no autenticado"
                )
            }
            viewModelScope.launch {
                _effect.send(DashboardEffect.ShowErrorToast("Usuario no autenticado"))
            }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.UserOfflineRequest(
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (!success) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al enviar solicitud de desconexión"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error al enviar solicitud de desconexión"))
                } else {
                    _state.update { it.copy(isConnected = false) }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al desconectarse: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error al desconectarse: ${e.message}"))
            }
        }
    }

    private fun acceptService(serviceId: Int, userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Usuario no autenticado") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Usuario no autenticado")) }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.UserToPickupRequest(
                    serviceId = serviceId,
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (!success) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al aceptar servicio"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error al aceptar servicio"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al aceptar servicio: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error al aceptar servicio: ${e.message}"))
            }
        }
    }

    private fun declineService(serviceId: Int, userId: Int, token: String) {
        // Assuming decline doesn't send a WebSocket message; clear the service
        _state.update { it.copy(userService = null, serviceStage = null, isLoading = false) }
        viewModelScope.launch {
            _effect.send(DashboardEffect.ActionConfirmed("Servicio declinado"))
        }
    }

    private fun arrivedToPickup(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Usuario no autenticado") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Usuario no autenticado")) }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val waitingRequest = WebSocketMessage.UserWaitingRequest(
                    userId = userId,
                    token = token
                )
                val callRequest = WebSocketMessage.UserCallRequest(
                    userId = userId,
                    token = token
                )
                val success1 = sendMessageUseCase(waitingRequest)
                val success2 = sendMessageUseCase(callRequest)
                if (!success1 || !success2) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al confirmar llegada"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error al confirmar llegada"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al confirmar llegada: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error al confirmar llegada: ${e.message}"))
            }
        }
    }

    private fun confirmPickup(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Usuario no autenticado") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Usuario no autenticado")) }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.UserToDropOffRequest(
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (!success) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al confirmar recogida"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error al confirmar recogida"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al confirmar recogida: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error al confirmar recogida: ${e.message}"))
            }
        }
    }

    private fun completeService(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Usuario no autenticado") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Usuario no autenticado")) }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.UserOnlineRequest(
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (success) {
                    _state.update { it.copy(userService = null, serviceStage = null) }
                    _effect.send(DashboardEffect.ActionConfirmed("Servicio completado"))
                } else {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al completar servicio"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error al completar servicio"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al completar servicio: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error al completar servicio: ${e.message}"))
            }
        }
    }
}