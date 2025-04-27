package com.jmiranda.td_app.presentation.ui.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.presentation.ui.viewmodel.WebSocketViewModel
import org.koin.compose.viewmodel.koinViewModel

// Función Composable principal que ahora incluye la lógica condicional
@Composable
fun WebSocketScreen(modifier: Modifier = Modifier) {
    val viewModel: WebSocketViewModel = koinViewModel()
    val loginUiState by viewModel.loginUiState.collectAsState()

    // Mostrar la pantalla principal o de chat
    ChatScreen(
        modifier = modifier,
        viewModel = viewModel, // Pasar ViewModel si ChatScreen lo necesita
        loggedInUser = loginUiState.loggedInUser
    ) // Pasar datos del usuario logueado

}

// --- Función Composable para la pantalla de Chat/Principal (Ejemplo básico) ---

@Composable
fun ChatScreen(modifier: Modifier = Modifier, viewModel: WebSocketViewModel, loggedInUser: User?) {
    val messages by viewModel.messages.collectAsState() // Observa los mensajes generales
    val connectionStatus by viewModel.connectionStatus.collectAsState() // Observa el estado de conexión

    // Considerar usar un LazyColumn para la lista de mensajes en una app real
    val latestMessage = messages.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Bienvenido, ${loggedInUser?.name ?: "Usuario"}")
        Text("Estado WS: ${formatConnectionStatus(connectionStatus)}")
        Spacer(Modifier.height(16.dp))
        Text("Último mensaje recibido:")
        Text(latestMessage?.text ?: "Esperando mensajes...")

        // Aquí iría tu interfaz de chat real (LazyColumn para mensajes, campo para escribir, etc.)
        // Puedes usar viewModel.sendMessage() para enviar mensajes generales
    }
}


// Helper function to format connection status (same as before)
fun formatConnectionStatus(status: ConnectionStatus): String {
    return when (status) {
        ConnectionStatus.Connecting -> "Conectando..."
        ConnectionStatus.Connected -> "Conectado"
        is ConnectionStatus.Disconnected -> "Desconectado (${status.code} - ${status.reason ?: "Sin razón"})"
        is ConnectionStatus.Error -> "Error: ${status.cause.localizedMessage ?: status.cause.message ?: "Desconocido"}"
    }
}

// @Preview (Mantén o adapta si quieres previsualizar la LoginScreen)
//@Preview(showBackground = true)
//@Composable
//fun PreviewLoginScreen() {
//    TDAPPTheme {
//        LoginScreen(
//            loginUiState = LoginUiState(username = "test", password = "password"),
//            connectionStatus = ConnectionStatus.Disconnected(null, null),
//            onUsernameChange = {},
//            onPasswordChange = {},
//            onLoginClick = {},
//            onConnectClick = {}
//        )
//    }
//}