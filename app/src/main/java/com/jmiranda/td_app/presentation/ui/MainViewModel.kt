package com.jmiranda.td_app.presentation.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.usecase.auth.GetAuthTokenUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetCurrentUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetIsLoggedInUseCase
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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainViewModel(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getIsLoggedInUseCase: GetIsLoggedInUseCase,
    private val getAuthTokenUseCase: GetAuthTokenUseCase,
    private val logoutUseCase: LogoutUserUseCase,
    private val isConnectedUseCase: IsConnectedUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
) : ViewModel() {
    // Estados expuestos
    private val _uiState = MutableStateFlow(MainViewState())
    val uiState: StateFlow<MainViewState> = _uiState.asStateFlow()

    private val _effect = Channel<MainEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    // Estados derivados de los use cases
    val currentUser: StateFlow<User?> = getCurrentUserUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val isLoggedIn: StateFlow<Boolean> = getIsLoggedInUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), false)

    val authToken: StateFlow<String?> = getAuthTokenUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    // Job para controlar actualizaciones periódicas
    private var locationUpdateJob: Job? = null

    // Flag para controlar el primer envío de ubicación al ir online
    private var pendingInitialLocationSend = false

    init {
        observeUserChanges()
        observeLocationChanges()
    }

    private fun observeUserChanges() {
        viewModelScope.launch {
            currentUser.collect { user ->
                val currentStatus = user?.presence_status
                val previousUser = _uiState.value.user
                val previousStatus = previousUser?.presence_status

                // Actualizar estado con el usuario actual
                _uiState.update { it.copy(user = user) }

                // Detectar transición offline -> online
                if (previousStatus != "online" && currentStatus == "online") {
                    handleUserGoesOnline(user)
                }

                // Controlar actualizaciones de ubicación según el estado
                when (currentStatus) {
                    "online" -> processIntent(MainIntent.StartLocationUpdates)
                    "offline" -> {
                        processIntent(MainIntent.StopLocationUpdates)
                        pendingInitialLocationSend = false // Reset flag si va offline
                    }
                }
            }
        }
    }

    private fun observeLocationChanges() {
        viewModelScope.launch {
            uiState.collect { state ->
                // Si hay un envío inicial pendiente y ahora tenemos ubicación y token
                if (pendingInitialLocationSend &&
                    state.user?.presence_status == "online" &&
                    state.lastKnownLatitude != null &&
                    state.lastKnownLongitude != null &&
                    authToken.value != null) {

                    Log.d("MainViewModel", "Enviando ubicación inicial pendiente")
                    sendLocationUpdate(
                        state.user.id,
                        state.lastKnownLatitude,
                        state.lastKnownLongitude,
                        authToken.value!!,
                        isImmediate = true
                    )
                    pendingInitialLocationSend = false
                }
            }
        }
    }

    private fun handleUserGoesOnline(user: User?) {
        val latitude = _uiState.value.lastKnownLatitude
        val longitude = _uiState.value.lastKnownLongitude
        val token = authToken.value

        Log.d("MainViewModel", "Usuario va online - latitude: $latitude, longitude: $longitude, token: $token")

        if (user != null && latitude != null && longitude != null && token != null) {
            // Tenemos todos los datos, enviar inmediatamente
            sendLocationUpdate(user.id, latitude, longitude, token, isImmediate = true)
        } else {
            // Faltan datos, marcar como pendiente para enviar cuando estén disponibles
            Log.d("MainViewModel", "Marcando envío inicial como pendiente - esperando datos completos")
            pendingInitialLocationSend = true
            sendEffect(MainEffect.ShowToast("Preparando envío de ubicación inicial..."))
        }
    }


    fun processIntent(intent: MainIntent) {
        when (intent) {
            MainIntent.StartLocationUpdates -> startLocationUpdates()
            MainIntent.StopLocationUpdates -> stopLocationUpdates()
            is MainIntent.UpdateUserLocation -> updateUserLocation(
                intent.latitude,
                intent.longitude
            )
            MainIntent.SendLocationUpdate -> sendLocationUpdate()
            MainIntent.SendPing -> sendPing()
        }
    }

    private fun startLocationUpdates() {
        val user = _uiState.value.user
        if (_uiState.value.isTrackingLocation || user?.presence_status != "online") {
            return
        }

        _uiState.update { it.copy(isTrackingLocation = true) }

        locationUpdateJob?.cancel()
        locationUpdateJob = viewModelScope.launch {
            while (_uiState.value.isTrackingLocation && _uiState.value.user?.presence_status == "online") {
                val state = _uiState.value
                if (state.lastKnownLatitude != null && state.lastKnownLongitude != null) {
                    processIntent(MainIntent.SendLocationUpdate)
                } else {
                    sendEffect(MainEffect.ShowToast("Esperando datos de ubicación..."))
                }
//                delay(30_000) // 30 segundos
                delay(15_000) // 15 segundos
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
                previousLatitude = it.lastKnownLatitude,
                previousLongitude = it.lastKnownLongitude,
                lastKnownLatitude = latitude,
                lastKnownLongitude = longitude,
                locationUpdateTimestamp = System.currentTimeMillis()
            )
        }
    }

    private fun sendLocationUpdate() {
        val state = _uiState.value
        val user = state.user ?: return
        val token = authToken.value ?: return
        val latitude = state.lastKnownLatitude ?: return
        val longitude = state.lastKnownLongitude ?: return

        val locationChanged = hasLocationChangedSignificantly(latitude, longitude)

        if (locationChanged) {
            sendLocationUpdate(user.id, latitude, longitude, token, isImmediate = false)
        } else {
            sendPing()
        }
    }

    private fun sendLocationUpdate(
        userId: Int,
        latitude: Double,
        longitude: Double,
        token: String,
        isImmediate: Boolean
    ) {
        viewModelScope.launch {
            try {
                val locationUpdateRequest = WebSocketMessage.LocationUpdateRequest(
                    userId = userId,
                    latitude = latitude,
                    longitude = longitude,
                    token = token
                )

                val logMessage = if (isImmediate) "inmediato" else "periódico"
                Log.d(
                    "MainViewModel",
                    "Enviando LocationUpdateRequest $logMessage: $locationUpdateRequest"
                )

                val success = sendMessageUseCase(locationUpdateRequest)
                val message = if (isImmediate) "Ubicación inicial enviada" else "Ubicación enviada"
                val errorMessage =
                    if (isImmediate) "No se pudo enviar la ubicación inicial" else "No se pudo enviar la ubicación"

                if (success) {
                    sendEffect(MainEffect.ShowToast(message))
                } else {
                    sendEffect(MainEffect.ShowError(errorMessage))
                }
            } catch (e: Exception) {
                val errorMessage =
                    if (isImmediate) "Error al enviar ubicación inicial" else "Error al enviar ubicación"
                Log.e("MainViewModel", "$errorMessage: ${e.message}")
                sendEffect(MainEffect.ShowError("$errorMessage: ${e.message}"))
            }
        }
    }

    private fun sendPing() {
        viewModelScope.launch {
            try {
                Log.d("MainViewModel", "Enviando PingRequest")
                val success = sendMessageUseCase(WebSocketMessage.PingRequest)

                if (success) {
                    sendEffect(MainEffect.ShowToast("Ping enviado"))
                } else {
                    sendEffect(MainEffect.ShowError("No se pudo enviar el ping"))
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error al enviar ping: ${e.message}")
                sendEffect(MainEffect.ShowError("Error al enviar ping: ${e.message}"))
            }
        }
    }

    private fun hasLocationChangedSignificantly(newLat: Double, newLong: Double): Boolean {
        val state = _uiState.value
        val oldLat = state.previousLatitude
        val oldLong = state.previousLongitude

        if (oldLat == null || oldLong == null) return true

        val threshold = 0.000001 // 10 Metros
        return abs(oldLat - newLat) > threshold || abs(oldLong - newLong) > threshold
    }

    private fun sendEffect(effect: MainEffect) {
        _effect.trySend(effect)
    }

    fun logout() {
        viewModelScope.launch {
            try {
                processIntent(MainIntent.StopLocationUpdates)
                pendingInitialLocationSend = false

                // Enviar mensaje de offline si está conectado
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
                sendEffect(MainEffect.ShowError("Error durante el logout: ${e.message}"))
            }
        }
    }

    override fun onCleared() {
        Log.d("MainViewModel", "ViewModel destruido")
        locationUpdateJob?.cancel()
        super.onCleared()
    }
}