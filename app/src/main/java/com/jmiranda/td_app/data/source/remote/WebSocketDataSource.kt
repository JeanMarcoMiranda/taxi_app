package com.jmiranda.td_app.data.source.remote

import android.util.Log
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.http.HttpMethod
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.Json.Default.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.math.pow
import kotlin.coroutines.cancellation.CancellationException

class WebSocketDataSource(
    private val client: HttpClient,
    private val baseUrl: String,
    private val json: Json,
    private val scope: CoroutineScope,
) {
    private val TAG = "WebSocketDataSource"

    // Constantes para la reconexión con backoff exponencial
    private companion object {
        const val MAX_BACKOFF_TIME = 120_000L  // Máximo tiempo de backoff (2 minutos)
        const val INITIAL_BACKOFF_TIME = 1_000L  // Tiempo inicial de backoff (1 segundo)
        const val BACKOFF_MULTIPLIER = 1.5  // Multiplicador para cálculo de backoff
    }

    // Variables para la reconexión
    private var currentBackoffTime = INITIAL_BACKOFF_TIME
    private var retryAttempt = 0
    private val isConnecting = AtomicBoolean(false)
    private val intentionalDisconnect = AtomicBoolean(false)

    // Flujos de estado y mensajes
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: Flow<ConnectionState> = _connectionState.asStateFlow()

    private val _messages = MutableSharedFlow<WebSocketMessage.Message>(replay = 0)
    val messages: Flow<WebSocketMessage.Message> = _messages.asSharedFlow()

    // Cola de mensajes pendientes
    private val pendingMessages = Channel<WebSocketMessage.Message>(Channel.UNLIMITED)

    // Sesión WebSocket y trabajo de conexión
    private var webSocketSession: WebSocketSession? = null
    private var connectionJob: Job? = null

    /**
     * Conecta al servidor WebSocket
     */
    suspend fun connect() {
        // Si ya está conectado o conectándose, no hacer nada
        if (isConnecting.getAndSet(true) || (webSocketSession?.isActive == true)) {
            Log.d(TAG, "Ya conectado o conectándose, ignorando solicitud de conexión")
            isConnecting.set(false)
            return
        }

        intentionalDisconnect.set(false)
        _connectionState.value = ConnectionState.Connecting

        connectionJob = scope.launch {
            try {
                // Parsear la URL base para extraer protocolo, host y puerto
                val (protocol, host, port) = parseUrl(baseUrl)

                client.webSocket(
                    method = HttpMethod.Get,
                    host = host,
                    port = port,
                    path = "/",
                    request = {
                        url.protocol = when (protocol) {
                            "wss" -> io.ktor.http.URLProtocol.WSS
                            else -> io.ktor.http.URLProtocol.WS
                        }
                    }
                ) {
                    webSocketSession = this
                    _connectionState.value = ConnectionState.Connected
                    Log.d(TAG, "Conexión WebSocket establecida")

                    // Restablecer backoff en conexión exitosa
                    currentBackoffTime = INITIAL_BACKOFF_TIME
                    retryAttempt = 0

                    // Supervisar mensajes entrantes y salientes
                    supervisorScope {
                        val messageJob = launch { receiveMessages() }
                        val pendingJob = launch { processPendingMessages() }

                        try {
                            // Esperar a que el job de mensajes termine
                            messageJob.join()
                        } finally {
                            pendingJob.cancel()
                        }
                    }

                    // Si no se desconectó intencionalmente, intentar reconectar
                    if (!intentionalDisconnect.get()) {
                        _connectionState.value = ConnectionState.Reconnecting
                        reconnect()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Falló la conexión WebSocket", e)
                _connectionState.value = ConnectionState.Error("Falló la conexión: ${e.message}", e)

                if (!intentionalDisconnect.get()) {
                    _connectionState.value = ConnectionState.Reconnecting
                    reconnect()
                }
            } finally {
                isConnecting.set(false)
            }
        }
    }

    /**
     * Analiza la URL WebSocket para extraer protocolo, host y puerto
     */
    private fun parseUrl(url: String): Triple<String, String, Int> {
        val protocol = url.substringBefore("://").lowercase()
        val withoutProtocol = url.substringAfter("://")

        val host: String
        val port: Int

        if (withoutProtocol.contains(":")) {
            host = withoutProtocol.substringBeforeLast(":")
            val portStr = withoutProtocol.substringAfterLast(":").substringBefore("/")
            port = portStr.toIntOrNull() ?: if (protocol == "wss") 443 else 80
        } else {
            host = withoutProtocol.substringBefore("/")
            port = if (protocol == "wss") 443 else 80
        }

        return Triple(protocol, host, port)
    }

    /**
     * Desconecta del servidor WebSocket
     */
    suspend fun disconnect() {
        intentionalDisconnect.set(true)
        connectionJob?.cancelAndJoin()
        webSocketSession?.close()
        webSocketSession = null
        _connectionState.value = ConnectionState.Disconnected
        Log.d(TAG, "WebSocket desconectado")
    }

    /**
     * Envía un mensaje al servidor WebSocket
     */
    suspend fun sendMessage(message: WebSocketMessage.Message): Boolean {
        val session = webSocketSession

        return if (session?.isActive == true) {
            try {
                val jsonString = encodeMessageToString(message)
                session.send(Frame.Text(jsonString))
                Log.d(TAG, "Mensaje enviado: $jsonString")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error al enviar mensaje", e)
                pendingMessages.send(message)
                false
            }
        } else {
            Log.d(TAG, "Conexión no activa, encolando mensaje para más tarde")
            pendingMessages.send(message)
            false
        }
    }

    /**
     * Verifica si el WebSocket está conectado
     */
    fun isConnected(): Boolean = webSocketSession?.isActive == true

    /**
     * Procesa los mensajes recibidos del WebSocket
     */
    private suspend fun WebSocketSession.receiveMessages() {
        try {
            incoming.consumeEach { frame ->
                if (frame is Frame.Text) {
                    val text = frame.readText()
                    Log.d(TAG, "Mensaje recibido: $text")
                    try {
                        parseAndEmitMessage(text)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error al procesar mensaje", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error durante recepción", e)
            if (e is CancellationException) throw e
        }
    }

    /**
     * Analiza y emite el mensaje recibido
     */
//    private suspend fun parseAndEmitMessage(text: String) {
//        val jsonObject = json.parseToJsonElement(text).jsonObject
//
//        when {
//            // Si tiene un campo status, es una respuesta
//            jsonObject.containsKey("status") -> {
//                val status = jsonObject["status"]?.jsonPrimitive?.int
//                if (status != null) {
//                    val jsonMessageData = jsonObject["data"]
//                    if (jsonMessageData != null) {
//                        when {
//                            jsonMessageData.jsonObject.containsKey("token") -> {
//                                val signInResponse = json.decodeFromString<WebSocketMessage.SignInResponse>(text)
//                                _messages.emit(signInResponse)
//                            }
//                            jsonMessageData.jsonObject.containsKey("message") -> {
//                                val messageElement = jsonMessageData.jsonObject["message"]
//                                Log.e(TAG, "messageElemente: ${messageElement}")
//                                Log.e(TAG, "messageElemente: ${messageElement?.jsonArray}")
//                                Log.e(TAG, "messageElemente: ${messageElement?.jsonObject}")
//                                when {
//                                    messageElement?.jsonArray != null -> {
//                                        Log.e(TAG, "JSON ARRAY")
//                                        // Handle ServiceHistoryResponse (array of service history entries)
//                                        try {
//                                            val serviceHistoryResponse = json.decodeFromString<WebSocketMessage.ServiceHistoryResponse>(text)
//                                            _messages.emit(serviceHistoryResponse)
//                                        } catch (e: Exception) {
//                                            Log.e(TAG, "Error deserializing ServiceHistoryResponse: $text", e)
//                                        }
//                                    }
//                                    messageElement?.jsonObject != null -> {
//                                        Log.e(TAG, "JSON Object")
//
//                                        val messageObject = messageElement.jsonObject
//                                        when {
//                                            messageObject.containsKey("userId") && messageObject.containsKey("serviceId") -> {
//                                                try {
//                                                    val serviceResponse = json.decodeFromString<WebSocketMessage.ServiceResponse>(text)
//                                                    _messages.emit(serviceResponse)
//                                                } catch (e: Exception) {
//                                                    Log.e(TAG, "Error deserializing ServiceResponse: $text", e)
//                                                }
//                                            }
//                                            messageObject.containsKey("id") && messageObject.containsKey("name") -> {
//                                                try {
//                                                    val connectionResponse = json.decodeFromString<WebSocketMessage.ConnectionResponse>(text)
//                                                    _messages.emit(connectionResponse)
//                                                } catch (e: Exception) {
//                                                    Log.e(TAG, "Error deserializing ConnectionResponse: $text", e)
//                                                }
//                                            }
//                                            else -> {
//                                                Log.w(TAG, "Formato de 'message' no reconocido como objeto: $text, messageElement: $messageElement")
//                                            }
//                                        }
//                                    }
//                                    else -> {
//                                        Log.w(TAG, "Campo 'message' no es un objeto ni un arreglo válido: $text, messageElement: $messageElement")
//                                    }
//                                }
//                            }
//                            else -> {
//                                try {
//                                    val genericResponse = json.decodeFromString<WebSocketMessage.GenericResponse>(text)
//                                    _messages.emit(genericResponse)
//                                } catch (e: Exception) {
//                                    Log.e(TAG, "Error deserializing GenericResponse: $text", e)
//                                }
//                            }
//                        }
//                    } else {
//                        try {
//                            val genericResponse = json.decodeFromString<WebSocketMessage.GenericResponse>(text)
//                            _messages.emit(genericResponse)
//                        } catch (e: Exception) {
//                            Log.e(TAG, "Error deserializing GenericResponse: $text", e)
//                        }
//                    }
//                }
//            }
//            jsonObject.containsKey("payload") -> {
//                val jsonMessageData = jsonObject["payload"]
//                if (jsonMessageData != null) {
//                    try {
//                        val userService = json.decodeFromString<WebSocketMessage.UserService>(text)
//                        _messages.emit(userService)
//                    } catch (e: Exception) {
//                        Log.e(TAG, "Error deserializing UserService: $text", e)
//                    }
//                }
//            }
//            else -> {
//                Log.d(TAG, "Formato de mensaje no manejado: $text")
//            }
//        }
//    }



    private suspend fun parseAndEmitMessage(text: String) {
        val jsonObject = json.parseToJsonElement(text).jsonObject

        when {
            // Si tiene un campo status, es una respuesta
            jsonObject.containsKey("status") -> {
                val status = jsonObject["status"]?.jsonPrimitive?.int
                if (status != null) {
                    val jsonMessageData = jsonObject["data"]
                    if (jsonMessageData != null) {
                        when {
                            // Caso específico para SignInResponse (contiene token)
                            jsonMessageData.jsonObject.containsKey("token") -> {
                                val signInResponse = json.decodeFromString<WebSocketMessage.SignInResponse>(text)
                                _messages.emit(signInResponse)
                            }

                            // Casos que contienen "message"
                            jsonMessageData.jsonObject.containsKey("message") -> {
                                val messageElement = jsonMessageData.jsonObject["message"]

                                when {
                                    // Si message es un array, es ServiceHistoryResponse
                                    messageElement is JsonArray -> {
                                        try {
                                            val serviceHistoryResponse = json.decodeFromString<WebSocketMessage.ServiceHistoryResponse>(text)
                                            _messages.emit(serviceHistoryResponse)
                                        } catch (e: Exception) {
                                            Log.e(TAG, "Error al parsear ServiceHistoryResponse: ${e.message}")
                                            handleGenericResponse(text)
                                        }
                                    }

                                    // Si message es un objeto
                                    messageElement is JsonObject -> {
                                        val messageObject = messageElement

                                        when {
                                            // Si contiene userId y serviceId, es ServiceResponse
                                            messageObject.containsKey("userId") && messageObject.containsKey("serviceId") -> {
                                                try {
                                                    val serviceResponse = json.decodeFromString<WebSocketMessage.ServiceResponse>(text)
                                                    _messages.emit(serviceResponse)
                                                } catch (e: Exception) {
                                                    Log.e(TAG, "Error al parsear ServiceResponse: ${e.message}")
                                                    handleGenericResponse(text)
                                                }
                                            }

                                            // Si no, probablemente es ConnectionResponse (con objeto User)
                                            else -> {
                                                try {
                                                    val connectionResponse = json.decodeFromString<WebSocketMessage.ConnectionResponse>(text)
                                                    _messages.emit(connectionResponse)
                                                } catch (e: Exception) {
                                                    Log.e(TAG, "Error al parsear ConnectionResponse: ${e.message}")
                                                    handleGenericResponse(text)
                                                }
                                            }
                                        }
                                    }

                                    // Si message no es ni array ni objeto válido
                                    else -> {
                                        Log.w(TAG, "Campo 'message' tiene formato inesperado: $text")
                                        handleGenericResponse(text)
                                    }
                                }
                            }

                            // Cualquier otra respuesta con data pero sin token ni message
                            else -> {
                                handleGenericResponse(text)
                            }
                        }
                    } else {
                        // No hay campo data, usar respuesta genérica
                        handleGenericResponse(text)
                    }
                }
            }

            // Si contiene payload, es un UserService
            jsonObject.containsKey("payload") -> {
                val jsonMessageData = jsonObject["payload"]
                if (jsonMessageData != null) {
                    try {
                        val userService = json.decodeFromString<WebSocketMessage.UserService>(text)
                        _messages.emit(userService)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error al parsear UserService: ${e.message}")
                        handleGenericResponse(text)
                    }
                }
            }

            // Formato no reconocido
            else -> {
                Log.d(TAG, "Formato de mensaje no manejado: $text")
                handleGenericResponse(text)
            }
        }
    }


    private suspend fun handleGenericResponse(text: String) {
        try {
            val genericResponse = json.decodeFromString<WebSocketMessage.GenericResponse>(text)
            _messages.emit(genericResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Error al parsear respuesta genérica: ${e.message}, texto: $text")
        }
    }

    /**
     * Procesa los mensajes que se encolaron mientras estaba desconectado
     */
    private suspend fun processPendingMessages() {
        for (message in pendingMessages) {
            val sent = try {
                val session = webSocketSession
                if (session?.isActive == true) {
                    val jsonString = encodeMessageToString(message)
                    session.send(Frame.Text(jsonString))
                    Log.d(TAG, "Mensaje pendiente enviado: $jsonString")
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al enviar mensaje pendiente", e)
                false
            }

            // Si no se pudo enviar, volver a encolar
            if (!sent) {
                pendingMessages.send(message)
                // Pausa para evitar un bucle infinito en caso de problemas
                delay(100)
            }
        }
    }

    /**
     * Intenta reconectar con backoff exponencial
     */
    private suspend fun reconnect() {
        if (intentionalDisconnect.get()) return

        val backoffTime = calculateBackoffTime()
        Log.d(TAG, "Reconectando en $backoffTime ms (intento $retryAttempt)")

        delay(backoffTime)
        retryAttempt++

        connect()
    }

    /**
     * Calcula el tiempo de backoff con crecimiento exponencial y jitter
     */
    private fun calculateBackoffTime(): Long {
        val baseBackoff = INITIAL_BACKOFF_TIME * BACKOFF_MULTIPLIER.pow(retryAttempt.toDouble()).toLong()
        val cappedBackoff = min(baseBackoff, MAX_BACKOFF_TIME)
        val jitterFactor = 0.8 + Math.random() * 0.4
        val backoff = (cappedBackoff * jitterFactor).toLong()
        currentBackoffTime = backoff
        return backoff
    }

    /**
     * Serializa los mensajes al formato JSON adecuado
     */
    private fun encodeMessageToString(message: WebSocketMessage.Message): String {
        return when (message) {
            is WebSocketMessage.SignInRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "login" to message.login,
                    "password" to message.password
                )
            )

            is WebSocketMessage.UserOnlineRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "token" to message.token
                )
            )

            is WebSocketMessage.UserOfflineRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "token" to message.token
                )
            )

            is WebSocketMessage.PingRequest -> buildJsonString(
                "action" to message.action
            )

            is WebSocketMessage.LocationUpdateRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "latitude" to message.latitude,
                    "longitude" to message.longitude,
                    "token" to message.token
                )
            )

            is WebSocketMessage.UserToPickupRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "serviceId" to message.serviceId,
                    "token" to message.token
                )
            )

            is WebSocketMessage.UserWaitingRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "token" to message.token
                )
            )

            is WebSocketMessage.UserCallRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "token" to message.token
                )
            )

            is WebSocketMessage.UserToDropOffRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "token" to message.token
                )
            )


            is WebSocketMessage.ServiceHistoryRequest -> buildJsonString(
                "action" to message.action,
                "payload" to mapOf(
                    "userId" to message.userId,
                    "token" to message.token
                )
            )

            else -> encodeToString(message)
        }
    }

    /**
     * Ayuda a construir un string JSON a partir de pares clave-valor
     */
    private fun buildJsonString(vararg pairs: Pair<String, Any?>): String {
        val stringBuilder = StringBuilder().append("{")

        pairs.forEachIndexed { index, (key, value) ->
            if (index > 0) stringBuilder.append(",")

            stringBuilder.append("\"$key\":")

            when (value) {
                is String -> stringBuilder.append("\"$value\"")
                is Map<*, *> -> {
                    stringBuilder.append("{")
                    value.entries.forEachIndexed { mapIndex, (mapKey, mapValue) ->
                        if (mapIndex > 0) stringBuilder.append(",")
                        stringBuilder.append("\"$mapKey\":")

                        when (mapValue) {
                            is String -> stringBuilder.append("\"$mapValue\"")
                            else -> stringBuilder.append(mapValue)
                        }
                    }
                    stringBuilder.append("}")
                }
                else -> stringBuilder.append(value)
            }
        }

        return stringBuilder.append("}").toString()
    }
}