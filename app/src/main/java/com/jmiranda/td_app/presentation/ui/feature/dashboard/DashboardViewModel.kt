package com.jmiranda.td_app.presentation.ui.feature.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.core.util.copyToClipboard
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.usecase.auth.GetCurrentUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.LogoutUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalUserUseCase
import com.jmiranda.td_app.domain.usecase.websocket.IsConnectedUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveConnectionStateUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

open class DashboardViewModel(
    private val observeConnectionStateUseCase: ObserveConnectionStateUseCase,
    private val observeMessagesUseCase: ObserveMessagesUseCase,
    private val isConnectedUseCase: IsConnectedUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val saveLocalUser: SaveLocalUserUseCase,
    private val logoutUseCase: LogoutUserUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    open val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val _effect = Channel<DashboardEffect>(Channel.BUFFERED)
    open val effect: Flow<DashboardEffect> = _effect.receiveAsFlow()

    private var connectionJob: Job? = null
    private var messageObserverJob: Job? = null
    private var userObserverJob: Job? = null

    val currentUser: StateFlow<User?> = getCurrentUserUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    init {
        setupUserObserver()
        setupConnectionObserver()
        setupMessageObserver()
    }

    private fun setupUserObserver() {
        userObserverJob?.cancel()
        userObserverJob = viewModelScope.launch {
            currentUser.collect { user ->
                _state.update { state ->
                    state.copy(
                        isConnected = when {
                            user == null -> false
                            user.presence_status == "offline" -> false
                            user.presence_status == "online" -> true
                            else -> state.isConnected // Preserve current value for other states
                        }
                    )
                }
            }
        }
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
                        _effect.send(DashboardEffect.ShowToast("Connected to server"))
                    }

                    is ConnectionState.Disconnected -> {
                        if (_state.value.isLoading) {
                            _state.update { it.copy(isLoading = false) }
                        }
                        _effect.send(DashboardEffect.ShowErrorToast("Disconnected from server"))
                    }

                    is ConnectionState.Error -> {
                        _effect.send(DashboardEffect.ShowErrorToast("Connection error: ${connectionState.message}"))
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
                            if (newStage in listOf("topickup", "waiting", "todropoff")) {
                                _state.update { it.copy(serviceStage = newStage) }
                            }

                            when (newStage) {
                                "online" -> {
                                    saveLocalUser(updatedUser)
                                    _effect.send(DashboardEffect.ShowToast("User is online"))
                                }

                                "offline" -> {
                                    saveLocalUser(updatedUser)
                                    _effect.send(DashboardEffect.ShowToast("User is offline"))
                                }

                                "topickup" -> _effect.send(DashboardEffect.ActionConfirmed("Heading to pickup location"))
                                "waiting" -> _effect.send(DashboardEffect.ActionConfirmed("Waiting for user"))
                                "todropoff" -> _effect.send(DashboardEffect.ActionConfirmed("Service in progress"))
                            }
                        } else {
                            val errorMsg = "User could not connect or disconnect"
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
                            _effect.send(DashboardEffect.ActionConfirmed("Service accepted"))
                        }
                    }

                    is WebSocketMessage.ServiceCanceledResponse -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                userService = null,
                                serviceStage = null
                            )
                        }
                        _effect.send(DashboardEffect.ActionConfirmed("Service canceled"))
                    }

                    is WebSocketMessage.GenericResponse -> {
                        _state.update { it.copy(isLoading = false) }
                        if (message.status == 200) {
                            _effect.send(DashboardEffect.ShowToast("State updated successfully"))
                        } else {
                            val errorMsg = message.error ?: "Error updating state"
                            _state.update {
                                it.copy(
                                    errorMessage = errorMsg,
                                    isLoading = false
                                )
                            }
                            _effect.send(DashboardEffect.ShowErrorToast(errorMsg))
                        }
                    }

                    is WebSocketMessage.InvalidCredentialsResponse -> {
                        _state.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = message.error,
                                isConnected = false,
                                userService = null,
                                serviceStage = null
                            )
                        }
                        _effect.send(DashboardEffect.ShowErrorToast(message.error))
                        logoutUseCase() // Clear DataStore
                        _effect.send(DashboardEffect.NavigateToOnboarding) // Navigate to onboarding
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
                    _effect.send(DashboardEffect.ShowConfirmationDialog("accept the service") {
                        acceptService(intent.serviceId, intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.DeclineService -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("decline the service") {
                        declineService(intent.serviceId, intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.ArrivedToPickup -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("confirm arrival") {
                        arrivedToPickup(intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.ConfirmPickup -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("confirm pickup") {
                        confirmPickup(intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.CallToClient -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("call the user") {
                        callToClient(intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.CompleteService -> {
                viewModelScope.launch {
                    _effect.send(DashboardEffect.ShowConfirmationDialog("complete the service") {
                        completeService(intent.userId, intent.token)
                    })
                }
            }

            is DashboardIntent.CopyDirectionToClipboard -> copyDirectionToClipboard(
                intent.context,
                intent.direction
            )
        }
    }

    private fun goOnline(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Unauthenticated user"
                )
            }
            viewModelScope.launch {
                _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user"))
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
                            errorMessage = "Error sending connection request"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error sending connection request"))
                } else {
                    _state.update { it.copy(isConnected = true) }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Connection error: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Connection error: ${e.message}"))
            }
        }
    }

    private fun goOffline(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Unauthenticated user"
                )
            }
            viewModelScope.launch {
                _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user"))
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
                            errorMessage = "Error sending disconnection request"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error sending disconnection request"))
                } else {
                    _state.update { it.copy(isConnected = false) }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Connection error: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Connection error: ${e.message}"))
            }
        }
    }

    private fun acceptService(serviceId: Int, userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Unauthenticated user") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user")) }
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
                            errorMessage = "Error accepting service"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error accepting service"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error accepting service: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error accepting service: ${e.message}"))
            }
        }
    }

    private fun declineService(serviceId: Int, userId: Int, token: String) {
        _state.update { it.copy(userService = null, serviceStage = null, isLoading = false) }
        viewModelScope.launch {
            _effect.send(DashboardEffect.ActionConfirmed("Service declined"))
        }
    }

    private fun arrivedToPickup(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Unauthenticated user") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user")) }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val waitingRequest = WebSocketMessage.UserWaitingRequest(
                    userId = userId,
                    token = token
                )
                val success1 = sendMessageUseCase(waitingRequest)
                if (!success1) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error confirming arrival"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error confirming arrival"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error confirming arrival: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error confirming arrival: ${e.message}"))
            }
        }
    }

    private fun confirmPickup(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Unauthenticated user") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user")) }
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
                            errorMessage = "Error confirming pickup"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error confirming pickup"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error confirming pickup: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error confirming pickup: ${e.message}"))
            }
        }
    }

    private fun completeService(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Unauthenticated user") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user")) }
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
                    _effect.send(DashboardEffect.ActionConfirmed("Service completed"))
                } else {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error completing service"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error completing service"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error completing service: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error completing service: ${e.message}"))
            }
        }
    }

    private fun callToClient(userId: Int, token: String) {
        if (userId <= 0 || token.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Unauthenticated user") }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Unauthenticated user")) }
            return
        }

        val clientPhone = _state.value.userService?.payload?.clientPhone
        if (clientPhone.isNullOrBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Client phone number not available"
                )
            }
            viewModelScope.launch { _effect.send(DashboardEffect.ShowErrorToast("Client phone number not available")) }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val request = WebSocketMessage.UserCallRequest(
                    userId = userId,
                    token = token
                )
                val success = sendMessageUseCase(request)
                if (success) {
                    _effect.send(DashboardEffect.ShowToast("Initiating call to client"))
                    // The actual phone call is handled in the UI layer
                } else {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error sending call request"
                        )
                    }
                    _effect.send(DashboardEffect.ShowErrorToast("Error sending call request"))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error initiating call: ${e.message}"
                    )
                }
                _effect.send(DashboardEffect.ShowErrorToast("Error initiating call: ${e.message}"))
            }
        }
    }

    private fun copyDirectionToClipboard(context: Context, direction: String) {
        viewModelScope.launch {
            val success = copyToClipboard(context, direction)
            if (success) {
                _effect.send(DashboardEffect.ShowToast("Address copied to clipboard"))
            } else {
                _effect.send(DashboardEffect.ShowErrorToast("Error copying address"))
            }
        }
    }
}