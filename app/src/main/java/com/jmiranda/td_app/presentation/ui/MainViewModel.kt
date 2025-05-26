package com.jmiranda.td_app.presentation.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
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
    // MVI state
    private val _uiState = MutableStateFlow(MainViewState())
    val uiState: StateFlow<MainViewState> = _uiState.asStateFlow()

    // Effect channel para eventos como toasts, navegación, etc.
    private val _effect = Channel<MainEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    // Job para manejar la transmisión periódica de ubicación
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
        // Observamos el usuario para verificar su estado
        observeUser()
        checkTokenValidity()
    }

    private fun observeUser() {
        viewModelScope.launch {
            currentUser.collect { user ->
                _uiState.update { currentState ->
                    currentState.copy(user = user)
                }

                // Si el usuario está online, comenzamos las actualizaciones
                // Si está offline, las detenemos
                if (user?.presence_status == "online") {
                    processIntent(MainIntent.StartLocationUpdates)
                } else if (user?.presence_status == "offline") {
                    processIntent(MainIntent.StopLocationUpdates)
                }
            }
        }
    }

    private fun checkTokenValidity() {
        viewModelScope.launch {
            isValidToken.collect { isValid ->
                if(!isValid) {
                   logoutUseCase()
                }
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
        // Si ya estamos rastreando, no hacemos nada
        if (_uiState.value.isTrackingLocation) return

        val user = _uiState.value.user

        // Solo empezamos a rastrear si el usuario está online
        if (user?.presence_status != "online") {
            return
        }

        // Actualizamos el estado para indicar que estamos rastreando
        _uiState.update { it.copy(isTrackingLocation = true) }

        // Iniciamos el job para enviar actualizaciones periódicas
        locationUpdateJob?.cancel()
        locationUpdateJob = viewModelScope.launch {
            while (true) {
                // Verificamos si el usuario sigue online
                val currentUser = _uiState.value.user
                if (!_uiState.value.isTrackingLocation || currentUser?.presence_status != "online") {
                    break
                }

                // Verificamos si tenemos ubicación
                val lastLat = _uiState.value.lastKnownLatitude
                val lastLong = _uiState.value.lastKnownLongitude

                if (lastLat != null && lastLong != null) {
                    // Si tenemos ubicación, enviamos ubicación o ping
                    processIntent(MainIntent.SendLocationUpdate)
                } else {
                    _effect.trySend(MainEffect.ShowToast("Esperando datos de ubicación..."))
                }

                // Esperamos 30 segundos antes de la siguiente actualización
                delay(30_000)
            }

            // Si salimos del loop, actualizamos el estado
            _uiState.update { it.copy(isTrackingLocation = false) }
        }
    }

    private fun stopLocationUpdates() {
        locationUpdateJob?.cancel()
        _uiState.update { it.copy(isTrackingLocation = false) }
    }

    private fun updateUserLocation(latitude: Double, longitude: Double) {
        // Verificamos si la ubicación ha cambiado significativamente
        val locationChanged = hasLocationChangedSignificantly(
            oldLat = _uiState.value.lastKnownLatitude,
            oldLong = _uiState.value.lastKnownLongitude,
            newLat = latitude,
            newLong = longitude
        )

        // Actualizamos el estado con la nueva ubicación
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

        // Para pruebas: Forzar envío de LocationUpdateRequest incluso sin cambio significativo
        // Comentar o eliminar esta línea después de las pruebas
        // val locationChanged = true // Forzar para pruebas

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
        // Si no tenemos ubicación anterior, consideramos que ha cambiado
        if (oldLat == null || oldLong == null) return true

        // Umbral mínimo de cambio para considerar que la ubicación ha cambiado (en grados)
        val threshold = 0.0001 // Aproximadamente 10 metros

        // Verificamos si la ubicación ha cambiado más que el umbral
        return abs(oldLat - newLat) > threshold || abs(oldLong - newLong) > threshold
    }

    override fun onCleared() {
        // Detenemos el job de actualización al destruir el ViewModel
        locationUpdateJob?.cancel()
        super.onCleared()
    }

    // Función para realizar el logout
    fun logout() {
        viewModelScope.launch {
            try {
                // Detenemos las actualizaciones de ubicación
                processIntent(MainIntent.StopLocationUpdates)

                // Enviamos mensaje de user.offline si es necesario
                val user = _uiState.value.user
                val token = _uiState.value.authToken

                if (user != null && token != null && isConnectedUseCase()) {
                    val offlineRequest = WebSocketMessage.UserOfflineRequest(
                        userId = user.id,
                        token = token
                    )
                    sendMessageUseCase(offlineRequest)
                }

                // Realizamos el logout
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