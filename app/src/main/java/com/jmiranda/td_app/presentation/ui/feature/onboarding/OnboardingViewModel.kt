package com.jmiranda.td_app.presentation.ui.feature.onboarding

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import com.jmiranda.td_app.domain.usecase.websocket.ConnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveConnectionStateUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val TAG = "OnboardingViewModel"

class OnboardingViewModel(
    private val connectWebSocketUseCase: ConnectWebSocketUseCase, // Use Case para iniciar/reintentar conexión
    private val observeConnectionStateUseCase: ObserveConnectionStateUseCase // Use Case para observar el estado
) : ViewModel() {

    // ** Estado de la UI (Model) **
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    // ** Canal de Intents **
    // Usamos Channel para procesar Intents uno a uno
    private val _intents = Channel<OnboardingIntent>(Channel.UNLIMITED) // UNLIMITED si quieres buffer ilimitado

    init {
        // Iniciar el procesamiento de Intents
        processIntents()

        // Iniciar la observación del estado de la conexión desde el dominio
        observeConnectionState()
    }

    // ** Recibir Intents desde la UI **
    fun handleIntent(intent: OnboardingIntent) {
        // Offer intenta enviar el intent sin suspender. trySend es similar.
        // Dependiendo del canal, podrías usar send (suspending) si la UI está en un CoroutineScope
        _intents.trySend(intent)
    }

    // ** Procesar Intents (Lógica de Negocio) **
    private fun processIntents() {
        viewModelScope.launch {
            _intents.consumeAsFlow().collect { intent -> // Consume los intents como un Flow
                when (intent) {
                    OnboardingIntent.InitializeConnection -> {
                        // No necesitamos cambiar el estado a Connecting aquí optimísticamente,
                        // la observación del Flow de dominio lo hará cuando realmente empiece
                        // a conectar.
                        connectWebSocketUseCase()
                    }
                    OnboardingIntent.RetryConnection -> {
                        // Opcional: Puedes resetear el estado de error y poner Connecting optimísticamente aquí
                        // o dejar que la observación del Flow lo maneje cuando connect() cambie el estado real.
                        _uiState.update {
                            it.copy(
                                errorMessage = null,
                                connectionState = ConnectionState.Connecting // Reset optimista
                            )
                        }
                        connectWebSocketUseCase()
                    }
                }
            }
        }
    }

    // ** Observar el Estado de la Conexión del Dominio y Actualizar el Estado de la UI **
    private fun observeConnectionState() {
        viewModelScope.launch {
            observeConnectionStateUseCase().collectLatest { domainState ->
                if(domainState is ConnectionState.Error) {
                    Log.d(TAG, "This is the error while connecting ${domainState.message}")
                }
                _uiState.update { currentState ->
                    currentState.copy(
                        connectionState = domainState,
                        // Mapear el estado del dominio al estado de la UI
                        errorMessage = if (domainState is ConnectionState.Error) "Connection failed: Try again" else null,
                        isButtonEnabled = domainState is ConnectionState.Connected // Botón habilitado solo si está conectado
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        _intents.close() // Cerrar el canal cuando el ViewModel se destruye
    }
}