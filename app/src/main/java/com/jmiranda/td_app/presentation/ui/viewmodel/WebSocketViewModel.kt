package com.jmiranda.td_app.presentation.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.Message
import com.jmiranda.td_app.domain.usecase.websocket.ConnectToWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketStatusUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ViewModel que usa los Casos de Uso
class WebSocketViewModel(
    private val connectUseCase: ConnectToWebSocketUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    observeMessagesUseCase: ObserveWebSocketMessagesUseCase, // Inyectado
    observeStatusUseCase: ObserveWebSocketStatusUseCase // Inyectado
) : ViewModel() {

    // Exponer los Flows del Dominio como StateFlows para la UI
    val messages: StateFlow<List<Message>> = observeMessagesUseCase()
        .runningFold(emptyList<Message>()) { acc, value -> acc + value } // Acumula mensajes en una lista
        .stateIn(
            scope = viewModelScope, // Vinculado al ciclo de vida del ViewModel
            started = SharingStarted.WhileSubscribed(5000), // Empieza a emitir cuando hay suscriptores
            initialValue = emptyList() // Valor inicial
        )

    val connectionStatus: StateFlow<ConnectionStatus> = observeStatusUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ConnectionStatus.Disconnected(null, "Initial") // Valor inicial
        )

    // Métodos para que la UI llame a los Casos de Uso
    fun connect(url: String) {
        connectUseCase(url)
    }

    fun sendMessage(text: String) {
        viewModelScope.launch { // Usar viewModelScope para operaciones suspend
            sendMessageUseCase(text)
        }
    }

    // Koin gestionará el cierre/cancelación cuando el ViewModel se destruya
    // Si necesitas cerrar explícitamente desde el ViewModel, añade un Caso de Uso o llama al repositorio
    // private val disconnectUseCase: DisconnectWebSocketUseCase // Si tienes uno
    // fun disconnect() { disconnectUseCase() }
}