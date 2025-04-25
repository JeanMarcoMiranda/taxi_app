package com.jmiranda.td_app.presentation.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme
import com.jmiranda.td_app.presentation.ui.viewmodel.LoginUiState
import com.jmiranda.td_app.presentation.ui.viewmodel.WebSocketViewModel
import org.koin.compose.viewmodel.koinViewModel

// Función Composable principal que ahora incluye la lógica condicional
@Composable
fun WebSocketScreen(modifier: Modifier = Modifier) {
    val viewModel: WebSocketViewModel = koinViewModel()
    val loginUiState by viewModel.loginUiState.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState() // Observa también el estado de conexión

    // Decide qué mostrar basándose en el estado de login
    if (loginUiState.isLoggedIn) {
        // Mostrar la pantalla principal o de chat
        ChatScreen(
            modifier = modifier,
            viewModel = viewModel, // Pasar ViewModel si ChatScreen lo necesita
            loggedInUser = loginUiState.loggedInUser // Pasar datos del usuario logueado
        )
    } else {
        // Mostrar la pantalla de login
        LoginScreen(
            modifier = modifier,
            loginUiState = loginUiState,
            connectionStatus = connectionStatus, // Pasar estado de conexión para mostrar si WS está listo
            onUsernameChange = viewModel::onUsernameChange,
            onPasswordChange = viewModel::onPasswordChange,
            onLoginClick = viewModel::onLoginClick,
            onConnectClick = { // Añadir opción de conectar WebSocket desde la UI de login si no está listo
                val serverUrl = "ws://192.168.1.33:3000" // <<< Reemplaza o inyecta
                viewModel.connect(serverUrl)
            }
        )
    }
}

// --- Nuevas Funciones Composable para la UI de Login ---

@Composable
fun LoginScreen(
    loginUiState: LoginUiState,
    connectionStatus: ConnectionStatus, // Recibe el estado de conexión
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onConnectClick: () -> Unit, // Callback para conectar WebSocket
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center // Centra verticalmente
    ) {
        Text(text = "Iniciar Sesión", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = loginUiState.username,
            onValueChange = onUsernameChange,
            label = { Text("Usuario") },
            isError = loginUiState.error != null, // Indica error visualmente
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = loginUiState.password,
            onValueChange = onPasswordChange,
            label = { Text("Contraseña") },
            isError = loginUiState.error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), // Oculta la contraseña
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        // Mostrar estado de conexión WebSocket
        Text(text = "Estado WS: ${formatConnectionStatus(connectionStatus)}", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))

        // Botón Conectar WebSocket (si no está conectado)
        if (connectionStatus != ConnectionStatus.Connected && connectionStatus != ConnectionStatus.Connecting) {
            Button(onClick = onConnectClick, enabled = !loginUiState.isLoading) {
                Text("Conectar WebSocket")
            }
            Spacer(Modifier.height(8.dp))
        }


        Button(
            onClick = onLoginClick,
            modifier = Modifier.fillMaxWidth(),
            enabled = !loginUiState.isLoading && connectionStatus == ConnectionStatus.Connected // Habilitar solo si no carga y WS conectado
        ) {
            if (loginUiState.isLoading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
            } else {
                Text("Ingresar")
            }
        }
        Spacer(Modifier.height(16.dp))

        // Mostrar mensaje de error
        if (loginUiState.error != null) {
            Text(text = loginUiState.error, color = MaterialTheme.colorScheme.error)
        }

        // Aquí podrías añadir navegación o mensaje de éxito si isLoggedIn fuera manejado
        // para mostrar un feedback temporal antes de navegar.
    }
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