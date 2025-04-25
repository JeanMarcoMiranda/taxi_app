package com.jmiranda.td_app.presentation.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.LoginRequestPayload
import com.jmiranda.td_app.domain.model.Message
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.WebSocketLoginResponseWrapper
import com.jmiranda.td_app.domain.usecase.auth.SignInUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectToWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketStatusUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

// ViewModel que usa los Casos de Uso

// Define el estado de la UI de Login
data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val loggedInUser: User? = null,
    val authToken: String? = null
)

class WebSocketViewModel(
    private val connectUseCase: ConnectToWebSocketUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val observeMessagesUseCase: ObserveWebSocketMessagesUseCase, // Inyectado
    observeStatusUseCase: ObserveWebSocketStatusUseCase, // Inyectado
    private val signInUseCase: SignInUseCase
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

    // --- Estado de la UI de Login ---
    private val _loginUiState = MutableStateFlow(LoginUiState())
    val loginUiState: StateFlow<LoginUiState> = _loginUiState.asStateFlow()

    // Configura el serializador JSON para parsear respuestas entrantes
    private val json = Json { ignoreUnknownKeys = true }

    init {
        // Iniciar la observación de mensajes entrantes al crear el ViewModel
        collectIncomingMessages()
    }

    // Función para observar y procesar mensajes entrantes
    private fun collectIncomingMessages() {
        viewModelScope.launch {
            observeMessagesUseCase().collect { message ->
                Log.d("WebSocketViewModel", "Mensaje recibido para procesar: ${message.text}")
                // Intentar parsear el mensaje como una respuesta de login
                try {
                    val loginResponse = json.decodeFromString<WebSocketLoginResponseWrapper>(message.text)
                    Log.d("WebSocketViewModel", "Mensaje parseado como respuesta login: $loginResponse")

                    if (loginResponse.status == 200) {
                        // Login exitoso
                        _loginUiState.update { currentState ->
                            currentState.copy(
                                isLoading = false,
                                error = null,
                                isLoggedIn = true,
                                loggedInUser = loginResponse.data?.user, // Guardar datos del usuario
                                authToken = loginResponse.data?.token // Guardar el token
                            )
                        }
                        Log.d("WebSocketViewModel", "Login Exitoso. Token: ${loginResponse.data?.token}")
                        // Aquí podrías navegar a la siguiente pantalla o guardar el token

                    } else {
                        // Login fallido (backend respondió con status != 200)
                        _loginUiState.update { currentState ->
                            currentState.copy(
                                isLoading = false,
                                error = loginResponse.error ?: "Login fallido con estado: ${loginResponse.status}",
                                isLoggedIn = false,
                                loggedInUser = null,
                                authToken = null
                            )
                        }
                        Log.w("WebSocketViewModel", "Login Fallido. Estado: ${loginResponse.status}, Error: ${loginResponse.error}")
                    }
                } catch (e: Exception) {
                    // El mensaje no es una respuesta de login válida o hubo un error de parseo
                    Log.d("WebSocketViewModel", "Mensaje no es respuesta de login o parseo fallido: ${e.message}")
                    // No actualizar el estado de login UI, ya que no es la respuesta esperada
                }
            }
        }
    }

    // --- Acciones de la UI de Login ---

    fun onUsernameChange(username: String) {
        _loginUiState.update { it.copy(username = username, error = null) } // Limpiar error al escribir
    }

    fun onPasswordChange(password: String) {
        _loginUiState.update { it.copy(password = password, error = null) } // Limpiar error al escribir
    }

    fun onLoginClick() {
        // Validar campos (ejemplo básico)
        if (loginUiState.value.username.isBlank() || loginUiState.value.password.isBlank()) {
            _loginUiState.update { it.copy(error = "Usuario y contraseña no pueden estar vacíos") }
            return
        }

        // Verificar si la conexión WebSocket está activa (opcional pero recomendado)
        if (connectionStatus.value != ConnectionStatus.Connected) {
            _loginUiState.update { it.copy(error = "WebSocket no conectado. Intentando conectar...") }
            // Intentar conectar si no lo está
            val serverUrl = "ws://192.168.1.33:3000" // <<< Reemplaza o inyecta
            connectUseCase(serverUrl)
            return
        }

        _loginUiState.update { it.copy(isLoading = true, error = null) }

        // Crear el payload de login del Dominio
        val loginPayload = LoginRequestPayload(
            login = loginUiState.value.username,
            password = loginUiState.value.password
        )

        // Lanzar la coroutine para llamar al Caso de Uso de login
        viewModelScope.launch {
            try {
                signInUseCase(loginPayload)
                // El estado de loading y éxito/error se actualizará al recibir la respuesta
                // en collectIncomingMessages(). No hacer update aquí.
            } catch (e: Exception) {
                // Manejar errores que puedan ocurrir *al enviar* el mensaje (ej. red, sesión cerrada)
                _loginUiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        error = "Error al enviar solicitud de login: ${e.localizedMessage ?: e.message}",
                        isLoggedIn = false,
                        loggedInUser = null,
                        authToken = null
                    )
                }
                Log.e("WebSocketViewModel", "Error al enviar solicitud de login", e)
            }
        }
    }

    // Opcional: Método para cerrar sesión (si el backend lo soporta vía WS u otro método)
    fun logout() {
        // Implementar lógica de logout, quizás enviar un mensaje de logout vía WS
        // _loginUiState.update { LoginUiState() } // Resetear estado de login
        // webSocketRepository.disconnect() // Desconectar si es necesario
    }

    // Métodos para que la UI llame a los Casos de Uso
    fun connect(url: String) {
        connectUseCase(url)
    }

    fun sendMessage(text: String) {
        viewModelScope.launch { // Usar viewModelScope para operaciones suspend
            sendMessageUseCase(text)
        }
    }
}