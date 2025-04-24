package com.jmiranda.td_app.data.repository

import android.util.Log
import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.Message
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.channels.consumeEach

// Implementación concreta del repositorio de Dominio
class WebSocketRepositoryImpl(
    private val client: HttpClient,
    private val applicationScope: CoroutineScope // Usar un ApplicationScope para la conexión
) : WebSocketRepository {

    // Exponer mensajes y estado usando Flows mutables
    private val _messages = MutableSharedFlow<Message>(replay = 0) // No mantener mensajes anteriores
    override fun observeMessages(): Flow<Message> = _messages.asSharedFlow()

    // Usar StateFlow para el estado actual, inicia como Disconnected
    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected(null, "Initial"))
    override fun observeConnectionStatus(): Flow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private var session: DefaultWebSocketSession? = null
    private var connectionJob: Job? = null // Job para gestionar la coroutine de conexión

    override fun connect(url: String) {
        if (connectionJob?.isActive == true) {
            Log.d("KtorWebSocketRepo", "Ya intentando conectar o conectado.")
            return
        }
        if (session?.isActive == true) {
            Log.d("KtorWebSocketRepo", "Sesión ya activa.")
            _connectionStatus.value = ConnectionStatus.Connected // Asegurar estado correcto
            return
        }


        _connectionStatus.value = ConnectionStatus.Connecting
        Log.d("KtorWebSocketRepo", "Iniciando conexión a $url")

        // Lanzar la coroutine de conexión en el ApplicationScope
        connectionJob = applicationScope.launch(Dispatchers.IO) {
            try {
                // Usa el cliente Ktor inyectado
                client.webSocket(url) {
                    session = this
                    _connectionStatus.value = ConnectionStatus.Connected
                    Log.d("KtorWebSocketRepo", "Conexión establecida")

                    // Lanza una coroutine para recibir mensajes
                    val receiveJob = launch {
                        try {
                            incoming.consumeEach { frame ->
                                if (frame is Frame.Text) {
                                    val text = frame.readText()
                                    Log.d("KtorWebSocketRepo", "Mensaje recibido: $text")
                                    // Emitir el mensaje a través del SharedFlow
                                    _messages.emit(Message(text = text, timestamp = System.currentTimeMillis(), isSentByMe = false))
                                }
                                // Manejar otros tipos de frames si es necesario
                            }
                        } catch (e: Exception) {
                            Log.e("KtorWebSocketRepo", "Error recibiendo mensajes", e)
                            // La excepción aquí puede ser por cierre inesperado o error de red
                            // Permitimos que propague para que el catch externo la maneje
                            throw e
                        } finally {
                            Log.d("KtorWebSocketRepo", "Receive job finalizado")
                        }
                    }

                    // Mantener el job principal del webSocket activo hasta que la sesión termine
                    // Esto asegura que la coroutine del webSocket no termine prematuramente.
                    // Cuando la conexión se cierra (limpiamente o por error), 'incoming' se cierra,
                    // 'receiveJob' terminará, y este job principal también terminará.
                    currentCoroutineContext().job.join()

                } // El bloque webSocket se cierra automáticamente al finalizar

            } catch (e: ClosedReceiveChannelException) {
                // Conexión cerrada limpiamente (el otro lado envió un Close frame)
                val closeReason = session?.closeReason?.await()
                Log.d("KtorWebSocketRepo", "Conexión cerrada por el peer: ${closeReason?.code} - ${closeReason?.message}")
                _connectionStatus.value = ConnectionStatus.Disconnected(closeReason?.code, closeReason?.message)
            } catch (e: WebSocketException) {
                // Errores específicos de WebSocket (ej. handshake fallido)
                Log.e("KtorWebSocketRepo", "Error WebSocket: ${e.message}", e)
                _connectionStatus.value = ConnectionStatus.Error(e)
                _connectionStatus.value = ConnectionStatus.Disconnected(null, e.message) // Pasar a desconectado después del error
            }
            catch (e: Exception) {
                // Otros errores de conexión o de la coroutine
                Log.e("KtorWebSocketRepo", "Fallo general de conexión WebSocket", e)
                _connectionStatus.value = ConnectionStatus.Error(e)
                _connectionStatus.value = ConnectionStatus.Disconnected(null, e.message ?: "Unknown Error") // Pasar a desconectado
            } finally {
                session = null
                // Asegurar que el estado sea desconectado si no es ya un estado de error que implique desconexión
                if (_connectionStatus.value is ConnectionStatus.Connecting || _connectionStatus.value is ConnectionStatus.Connected) {
                    _connectionStatus.value = ConnectionStatus.Disconnected(null, "Connection lost unexpectedly")
                }
                Log.d("KtorWebSocketRepo", "Coroutine de conexión finalizada")
            }
        }
    }

    override fun disconnect() {
        applicationScope.launch { // Lanzar en el mismo scope para coordinar
            try {
                session?.close(CloseReason(CloseReason.Codes.NORMAL, "Client requested disconnect"))
                Log.d("KtorWebSocketRepo", "Enviando frame de cierre (Repository)")
            } catch (e: Exception) {
                Log.e("KtorWebSocketRepo", "Error al enviar frame de cierre", e)
            } finally {
                // Cancelar el job de conexión para detener la reconexión si estuviera implementada
                connectionJob?.cancelAndJoin()
                connectionJob = null // Limpiar la referencia al job
                session = null
                _connectionStatus.value = ConnectionStatus.Disconnected(CloseReason.Codes.NORMAL.code, "Client disconnected") // Asegurar estado desconectado
                Log.d("KtorWebSocketRepo", "Recursos de WebSocket liberados")
            }
        }
    }

    override suspend fun sendMessage(message: String) {
        // Usar el scope para enviar el mensaje
        applicationScope.launch {
            if (session?.isActive == true) {
                try {
                    session?.send(message)
                    Log.d("KtorWebSocketRepo", "Mensaje enviado: $message")
                    // Opcional: Emitir el mensaje enviado por mí mismo
                    _messages.emit(Message(text = message, timestamp = System.currentTimeMillis(), isSentByMe = true))
                } catch (e: Exception) {
                    Log.e("KtorWebSocketRepo", "Error enviando mensaje: $message", e)
                    // Considerar actualizar el estado de conexión a error o desconectado si falla el envío
                }
            } else {
                Log.w("KtorWebSocketRepo", "Intentando enviar mensaje pero la sesión no está activa")
                // Considerar notificar a la UI que no se pudo enviar el mensaje
            }
        }.join() // Esperar a que el envío termine si es crítico (opcional)
    }

    override fun isConnected(): Boolean {
        return session?.isActive == true && _connectionStatus.value == ConnectionStatus.Connected
    }

    // Métodos privados para mapeo de datos si es necesario
    private fun mapKtorFrameToDomainMessage(frame: Frame): Message? {
        return if (frame is Frame.Text) {
            Message(text = frame.readText(), timestamp = System.currentTimeMillis(), isSentByMe = false)
        } else {
            null // Manejar otros tipos de frames si es necesario
        }
    }
}


