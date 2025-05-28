package com.jmiranda.td_app.presentation.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.usecase.auth.GetAuthTokenUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetCurrentUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetIsLoggedInUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetIsTokenValidUseCase
import com.jmiranda.td_app.domain.usecase.auth.LogoutUserUseCase
import com.jmiranda.td_app.domain.usecase.websocket.IsConnectedUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainViewModel(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getIsLoggedInUseCase: GetIsLoggedInUseCase,
    private val getIsTokenValidUseCase: GetIsTokenValidUseCase,
    private val getAuthTokenUseCase: GetAuthTokenUseCase,
    private val logoutUseCase: LogoutUserUseCase,
    private val isConnectedUseCase: IsConnectedUseCase,
    private val sendMessageUseCase: SendMessageUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(MainViewState())
    val uiState: StateFlow<MainViewState> = _uiState.asStateFlow()

    private val _effect = Channel<MainEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var locationUpdateJob: Job? = null

    val currentUser: StateFlow<User?> = getCurrentUserUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    val isLoggedIn: StateFlow<Boolean> = getIsLoggedInUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false
        )

    val authToken: StateFlow<String?> = getAuthTokenUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    val isValidToken: StateFlow<Boolean> = getIsTokenValidUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false
        )

    init {
        observeUser()
        checkTokenValidity()
    }

    private fun observeUser() {
        viewModelScope.launch {
            currentUser.collect { user ->
                val previousStatus = _uiState.value.previousPresenceStatus
                val currentStatus = user?.presence_status

                // Update the state with the current user and previous presence status
                _uiState.update { currentState ->
                    currentState.copy(
                        user = user,
                        previousPresenceStatus = currentStatus
                    )
                }

                // Check for offline-to-online transition
                if (previousStatus != "online" && currentStatus == "online") {
                    // Send immediate LocationUpdateRequest if location is available
                    val latitude = _uiState.value.lastKnownLatitude
                    val longitude = _uiState.value.lastKnownLongitude
                    val token = authToken.value
                    if (latitude != null && longitude != null && token != null && user != null) {
                        sendImmediateLocationUpdate(user.id, latitude, longitude, token)
                    } else {
                        Log.d("MainViewModel", "No location or token available for immediate update")
                        _effect.trySend(MainEffect.ShowToast("Esperando datos de ubicación para enviar actualización inicial"))
                    }
                }

                // Handle location updates based on presence status
                if (currentStatus == "online") {
                    processIntent(MainIntent.StartLocationUpdates)
                } else if (currentStatus == "offline") {
                    processIntent(MainIntent.StopLocationUpdates)
                }
            }
        }
    }

    private fun checkTokenValidity() {
        viewModelScope.launch {
            isValidToken.collect { isValid ->
                if (!isValid) {
                    logoutUseCase()
                }
            }
        }
    }

    private fun sendImmediateLocationUpdate(userId: Int, latitude: Double, longitude: Double, token: String) {
        viewModelScope.launch {
            try {
                val locationUpdateRequest = WebSocketMessage.LocationUpdateRequest(
                    userId = userId,
                    latitude = latitude,
                    longitude = longitude,
                    token = token
                )
                Log.d("MainViewModel", "Enviando LocationUpdateRequest inmediato: $locationUpdateRequest")
                val success = sendMessageUseCase(locationUpdateRequest)
                if (success) {
                    _effect.send(MainEffect.ShowToast("Ubicación inicial enviada"))
                } else {
                    _effect.send(MainEffect.ShowError("No se pudo enviar la ubicación inicial"))
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error al enviar ubicación inicial: ${e.message}")
                _effect.send(MainEffect.ShowError("Error al enviar ubicación inicial: ${e.message}"))
            }
        }
    }

    fun processIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.StartLocationUpdates -> startLocationUpdates()
            is MainIntent.StopLocationUpdates -> stopLocationUpdates()
            is MainIntent.UpdateUserLocation -> updateUserLocation(
                intent.latitude,
                intent.longitude
            )
            is MainIntent.SendLocationUpdate -> sendLocationUpdate()
            is MainIntent.SendPing -> sendPing()
        }
    }

    private fun startLocationUpdates() {
        if (_uiState.value.isTrackingLocation) return

        val user = _uiState.value.user
        if (user?.presence_status != "online") {
            return
        }

        _uiState.update { it.copy(isTrackingLocation = true) }

        locationUpdateJob?.cancel()
        locationUpdateJob = viewModelScope.launch {
            while (true) {
                val currentUser = _uiState.value.user
                if (!_uiState.value.isTrackingLocation || currentUser?.presence_status != "online") {
                    break
                }

                val lastLat = _uiState.value.lastKnownLatitude
                val lastLong = _uiState.value.lastKnownLongitude

                if (lastLat != null && lastLong != null) {
                    processIntent(MainIntent.SendLocationUpdate)
                } else {
                    _effect.trySend(MainEffect.ShowToast("Esperando datos de ubicación..."))
                }

                delay(30_000)
            }

            _uiState.update { it.copy(isTrackingLocation = false) }
        }
    }

    private fun stopLocationUpdates() {
        locationUpdateJob?.cancel()
        _uiState.update { it.copy(isTrackingLocation = false) }
    }

    private fun updateUserLocation(latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                lastKnownLatitude = latitude,
                lastKnownLongitude = longitude,
                locationUpdateTimestamp = System.currentTimeMillis()
            )
        }
    }

    private fun sendLocationUpdate() {
        val currentState = _uiState.value
        val user = currentState.user ?: return
        val token = authToken.value ?: return
        val latitude = currentState.lastKnownLatitude ?: return
        val longitude = currentState.lastKnownLongitude ?: return

        val locationChanged = hasLocationChangedSignificantly(
            oldLat = currentState.lastKnownLatitude,
            oldLong = currentState.lastKnownLongitude,
            newLat = latitude,
            newLong = longitude
        )

        Log.d("MainViewModel", "Enviando actualización: locationChanged=$locationChanged, lat=$latitude, lon=$longitude")
        if (locationChanged) {
            viewModelScope.launch {
                try {
                    val locationUpdateRequest = WebSocketMessage.LocationUpdateRequest(
                        userId = user.id,
                        latitude = latitude,
                        longitude = longitude,
                        token = token
                    )
                    Log.d("MainViewModel", "Enviando LocationUpdateRequest: $locationUpdateRequest")
                    val success = sendMessageUseCase(locationUpdateRequest)
                    if (success) {
                        _effect.send(MainEffect.ShowToast("Ubicación enviada"))
                    } else {
                        _effect.send(MainEffect.ShowError("No se pudo enviar la ubicación"))
                    }
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Error al enviar ubicación: ${e.message}")
                    _effect.send(MainEffect.ShowError("Error al enviar ubicación: ${e.message}"))
                }
            }
        } else {
            sendPing()
        }
    }

    private fun sendPing() {
        viewModelScope.launch {
            try {
                val pingRequest = WebSocketMessage.PingRequest
                Log.d("MainViewModel", "Enviando PingRequest")
                val success = sendMessageUseCase(pingRequest)
                if (success) {
                    _effect.send(MainEffect.ShowToast("Ping enviado"))
                } else {
                    _effect.send(MainEffect.ShowError("No se pudo enviar el ping"))
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error al enviar ping: ${e.message}")
                _effect.send(MainEffect.ShowError("Error al enviar ping: ${e.message}"))
            }
        }
    }

    private fun hasLocationChangedSignificantly(
        oldLat: Double?,
        oldLong: Double?,
        newLat: Double,
        newLong: Double
    ): Boolean {
        if (oldLat == null || oldLong == null) return true
        val threshold = 0.0001 // Aproximadamente 10 metros
        return abs(oldLat - newLat) > threshold || abs(oldLong - newLong) > threshold
    }

    override fun onCleared() {
        locationUpdateJob?.cancel()
        super.onCleared()
    }

    fun logout() {
        viewModelScope.launch {
            try {
                processIntent(MainIntent.StopLocationUpdates)
                val user = _uiState.value.user
                val token = authToken.value
                if (user != null && token != null && isConnectedUseCase()) {
                    val offlineRequest = WebSocketMessage.UserOfflineRequest(
                        userId = user.id,
                        token = token
                    )
                    sendMessageUseCase(offlineRequest)
                }
                logoutUseCase()
            } catch (e: Exception) {
                _effect.send(MainEffect.ShowError("Error durante el logout: ${e.message}"))
            }
        }
    }
}

// Estado para manejar el resultado del logout
sealed class LogoutState {
    object Idle : LogoutState()
    object Loading : LogoutState()
    object Success : LogoutState()
    data class Error(val message: String) : LogoutState()
}