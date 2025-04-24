package com.jmiranda.td_app.presentation.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme
import com.jmiranda.td_app.presentation.ui.viewmodel.WebSocketViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WebSocketScreen(modifier: Modifier = Modifier) {
    // Obtener el ViewModel inyectado por Koin dentro del Composable
    // 'koinViewModel()' es la forma Compose-aware de obtener ViewModels con Koin
    val viewModel: WebSocketViewModel = koinViewModel()

    // Observar los StateFlows del ViewModel como Compose State
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val messages by viewModel.messages.collectAsState()

    // Puedes usar collectAsStateWithLifecycle() si necesitas un manejo más estricto del ciclo de vida
    // val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    // val messages by viewModel.messages.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp) // Espacio entre elementos
    ) {
        // Mostrar el estado de la conexión
        Text(text = "Estado: ${formatConnectionStatus(connectionStatus)}")

        // Mostrar el último mensaje recibido (en un caso real, usarías LazyColumn para la lista)
        Text(text = "Último mensaje: ${messages.lastOrNull()?.text ?: "Ninguno"}")

        Spacer(Modifier.weight(1f)) // Empuja los botones hacia abajo

        // Campo de texto para enviar mensajes (Ejemplo simplificado con un TextField)
        var messageToSend by remember { mutableStateOf("") }
        OutlinedTextField(
            value = messageToSend,
            onValueChange = { messageToSend = it },
            label = { Text("Mensaje a enviar") },
            modifier = Modifier.fillMaxWidth()
        )


        // Botones para acciones
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(onClick = {
                // Llama al método del ViewModel al hacer clic
                // Asegúrate de obtener la URL de alguna fuente (config, etc.)
                // Para este ejemplo, la pongo aquí, pero Koin podría inyectarla en el ViewModel
                // Emulador
                // val serverUrl = "ws://10.0.2.2:3000" // <<< Reemplaza o inyecta
                // Dispositivo fisico
                val serverUrl = "ws://192.168.1.33:3000" // <<< Reemplaza o inyecta
                viewModel.connect(serverUrl)
            }) {
                Text("Conectar")
            }
            Button(onClick = {
                // Llama al método del ViewModel
                viewModel.sendMessage(messageToSend)
                messageToSend = "" // Limpiar campo después de enviar
            }) {
                Text("Enviar Mensaje")
            }
            // Puedes añadir un botón de desconectar si tienes el caso de uso
            // Button(onClick = { viewModel.disconnect() }) { Text("Desconectar") }
        }
    }
}

// Función de ayuda para formatear el estado (opcional)
fun formatConnectionStatus(status: ConnectionStatus): String {
    return when (status) {
        ConnectionStatus.Connecting -> "Conectando..."
        ConnectionStatus.Connected -> "Conectado"
        is ConnectionStatus.Disconnected -> "Desconectado (${status.code} - ${status.reason ?: "Sin razón"})"
        is ConnectionStatus.Error -> "Error: ${status.cause.localizedMessage ?: status.cause.message ?: "Desconocido"}"
    }
}


// Preview de la pantalla (opcional)
@Preview(showBackground = true)
@Composable
fun PreviewWebSocketScreen() {
    TDAPPTheme {
        WebSocketScreen()
    }
}