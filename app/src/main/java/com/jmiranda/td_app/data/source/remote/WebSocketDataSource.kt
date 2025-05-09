package com.jmiranda.td_app.data.source.remote

import android.util.Log
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.WebSocketMessage
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.http.HttpMethod
import io.ktor.websocket.* // <= ESTO es necesario (Frame, WebSocketSession, incoming, readText)
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

    // Maximum backoff time in milliseconds (2 minutes)
    private val MAX_BACKOFF_TIME = 120_000L

    // Initial backoff time in milliseconds (1 second)
    private val INITIAL_BACKOFF_TIME = 1_000L

    // Base multiplier for backoff calculation
    private val BACKOFF_MULTIPLIER = 1.5

    // Current backoff time
    private var currentBackoffTime = INITIAL_BACKOFF_TIME

    // Current retry attempt
    private var retryAttempt = 0

    // Connection state flow
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: Flow<ConnectionState> = _connectionState.asStateFlow()

    // Messages received from the server
    private val _messages = MutableSharedFlow<WebSocketMessage.Message>(replay = 0)
    val messages: Flow<WebSocketMessage.Message> = _messages.asSharedFlow()

    // Store pending messages when connection is not available
    private val pendingMessages = Channel<WebSocketMessage.Message>(Channel.UNLIMITED)

    // WebSocket session
    private var webSocketSession: WebSocketSession? = null

    // Indicates whether an intentional disconnect was requested
    private var intentionalDisconnect = false

    // Connection job
    private var connectionJob: Job? = null

    // Indicates whether we're currently trying to connect
    private var isConnecting = false

    /**
     * Connects to the WebSocket server
     */
    suspend fun connect() {
        if (isConnecting || (webSocketSession?.isActive == true)) {
            Log.d(TAG, "Already connected or connecting, ignoring connect request")
            return
        }

        intentionalDisconnect = false
        isConnecting = true
        _connectionState.value = ConnectionState.Connecting

        connectionJob = scope.launch {
            try {
                // Parse the baseUrl to extract protocol, host, and port
                val (protocol, host, port) = parseUrl(baseUrl)

                client.webSocket(
                    method = HttpMethod.Get,
                    host = host,
                    port = port,
                    path = "/",
                    request = {
                        // Ensure the correct protocol is used (ws or wss)
                        url.protocol = when (protocol) {
                            "wss" -> io.ktor.http.URLProtocol.WSS
                            else -> io.ktor.http.URLProtocol.WS
                        }
                    }
                ) {
                    webSocketSession = this
                    _connectionState.value = ConnectionState.Connected
                    Log.d(TAG, "WebSocket connection established")

                    // Reset backoff on successful connection
                    currentBackoffTime = INITIAL_BACKOFF_TIME
                    retryAttempt = 0

                    // Launch a job to handle incoming messages
                    val messageJob = launch { receiveMessages() }

                    // Launch a job to send pending messages
                    val pendingJob = launch { processPendingMessages() }

                    // Wait for the session to complete
                    messageJob.join()
                    pendingJob.cancel()

                    // If not intentionally disconnected, attempt to reconnect
                    if (!intentionalDisconnect) {
                        _connectionState.value = ConnectionState.Reconnecting
                        reconnect()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "WebSocket connection failed", e)
                _connectionState.value = ConnectionState.Error("Connection failed: ${e.message}", e)


//                if (!intentionalDisconnect) {
//                    _connectionState.value = ConnectionState.Reconnecting
//                    reconnect()
//                }
            } finally {
                isConnecting = false
            }
        }
    }

    /**
     * Parses the WebSocket URL to extract protocol, host, and port
     */
    private fun parseUrl(url: String): Triple<String, String, Int> {
        // Extract protocol (ws or wss)
        val protocol = url.substringBefore("://").lowercase()
        val withoutProtocol = url.substringAfter("://")

        // Extract host and port
        val host: String
        val port: Int

        if (withoutProtocol.contains(":")) {
            // Port is explicitly specified
            host = withoutProtocol.substringBeforeLast(":")
            val portStr = withoutProtocol.substringAfterLast(":").substringBefore("/")
            port = portStr.toIntOrNull() ?: if (protocol == "wss") 443 else 80
        } else {
            // No port specified, use default based on protocol
            host = withoutProtocol.substringBefore("/")
            port = if (protocol == "wss") 443 else 80
        }

        return Triple(protocol, host, port)
    }

    /**
     * Disconnects from the WebSocket server
     */
    suspend fun disconnect() {
        intentionalDisconnect = true
        connectionJob?.takeIf { it.isActive }?.cancel()
        webSocketSession?.close()
        webSocketSession = null
        _connectionState.value = ConnectionState.Disconnected
        Log.d(TAG, "WebSocket disconnected")
    }

    /**
     * Sends a message to the WebSocket server
     */
    suspend fun sendMessage(message: WebSocketMessage.Message): Boolean {
        val session = webSocketSession

        return if (session?.isActive == true) {
            try {
                // Usar el nuevo serializador
                val jsonString = json.encodeMessageToString(message)
                session.send(Frame.Text(jsonString))
                Log.d(TAG, "Message sent: $jsonString")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send message", e)
                // Add to pending messages queue for retry
                pendingMessages.send(message)
                false
            }
        } else {
            Log.d(TAG, "Connection not active, queueing message for later")
            // Queue message for when connection is available
            pendingMessages.send(message)
            false
        }
    }

    /**
     * Checks if the WebSocket is connected
     */
    fun isConnected(): Boolean {
        return webSocketSession?.isActive == true
    }

    /**
     * Processes messages received from the WebSocket
     */
    private suspend fun WebSocketSession.receiveMessages() {
        try {
            incoming.consumeEach { frame ->
                if (frame is Frame.Text) {
                    val text = frame.readText()
                    Log.d(TAG, "Message received: $text")

                    try {
                        // Parsear el mensaje basado en el campo action o status
                        val jsonObject = json.parseToJsonElement(text).jsonObject

                        // Determinar el tipo de mensaje basado en la estructura recibida
                        when {
                            // Si tiene un campo status, es una respuesta
                            jsonObject.containsKey("status") -> {
                                val status = jsonObject["status"]?.jsonPrimitive?.int

                                if (status != null) {
                                    val jsonMessageData = jsonObject["data"]
                                    if (jsonMessageData != null) {
                                        if (jsonMessageData.jsonObject.containsKey("token") == true) {
                                            // Usar decodeFromString directamente con el texto JSON original
                                            val signInResponse =
                                                json.decodeFromString<WebSocketMessage.SignInResponse>(
                                                    text
                                                )

                                            _messages.emit(signInResponse)
                                        } else if (jsonMessageData.jsonObject.containsKey("message") == true) {
                                            val messageObject = jsonMessageData.jsonObject["message"]?.jsonObject

                                            if (messageObject != null) {
                                                if (messageObject.containsKey("userId") && messageObject.containsKey("serviceId")) {
                                                    val serviceResponse =
                                                        json.decodeFromString<WebSocketMessage.ServiceResponse>(text)
                                                    _messages.emit(serviceResponse)
                                                } else {
                                                    val connectionResponse =
                                                        json.decodeFromString<WebSocketMessage.ConnectionResponse>(text)
                                                    _messages.emit(connectionResponse)
                                                }
                                            } else {
                                                Log.w(TAG, "'message' field is not a valid object: $text")
                                            }
                                        }
                                    } else {
                                        // Es una respuesta genérica
                                        val genericResponse =
                                            json.decodeFromString<WebSocketMessage.GenericResponse>(
                                                text
                                            )
                                        _messages.emit(genericResponse)
                                    }
                                }
                            }

                            jsonObject.containsKey("payload") -> {
                                val jsonMessageData = jsonObject["payload"]

                                if (jsonMessageData != null) {
                                    val userService =
                                        json.decodeFromString<WebSocketMessage.UserService>(text)

                                    _messages.emit(userService)
                                }
                            }
                            // Otros tipos de mensajes según necesidad...
                            else -> {
                                Log.d(TAG, "Unhandled message format: $text")
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing message", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error while receiving", e)
            if (e is CancellationException) throw e
        }
    }

    /**
     * Processes messages that were queued while disconnected
     */
    private suspend fun processPendingMessages() {
        for (message in pendingMessages) {
            sendMessage(message)
        }
    }

    /**
     * Attempts to reconnect with exponential backoff
     */
    private suspend fun reconnect() {
        if (intentionalDisconnect) return

        // Calculate backoff time with jitter
        val backoffTime = calculateBackoffTime()
        Log.d(TAG, "Reconnecting in $backoffTime ms (attempt $retryAttempt)")

        delay(backoffTime)
        retryAttempt++

        // Try to connect again
        connect()
    }

    /**
     * Calculates the backoff time with exponential growth and jitter
     */
    private fun calculateBackoffTime(): Long {
        // Calculate base backoff with exponential growth
        val baseBackoff =
            INITIAL_BACKOFF_TIME * BACKOFF_MULTIPLIER.pow(retryAttempt.toDouble()).toLong()

        // Apply maximum limit
        val cappedBackoff = min(baseBackoff, MAX_BACKOFF_TIME)

        // Add jitter (±20%)
        val jitterFactor = 0.8 + Math.random() * 0.4

        // Calculate final backoff time
        val backoff = (cappedBackoff * jitterFactor).toLong()

        // Update for next time
        currentBackoffTime = backoff

        return backoff
    }

    // Extensión para serializar los mensajes en formato JSON adecuado
    fun Json.encodeMessageToString(message: WebSocketMessage.Message): String {
        return when (message) {
            is WebSocketMessage.SignInRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "login": "${message.login}",
                    "password": "${message.password}"
                }
            }
            """.trimIndent()
            }

            is WebSocketMessage.UserOnlineRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "token": "${message.token}"
                }
            }
            """.trimIndent()
            }

            is WebSocketMessage.UserOfflineRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "token": "${message.token}"
                }
            }
            """.trimIndent()
            }

            is WebSocketMessage.PingRequest -> {
                """
            {
                "action": "${message.action}"
            }
            """.trimIndent()
            }

            is WebSocketMessage.LocationUpdateRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "latitude": ${message.latitude},
                    "longitude": ${message.longitude},
                    "token": "${message.token}"
                }
            }
            """.trimIndent()
            }

            is WebSocketMessage.UserToPickupRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "serviceId": ${message.serviceId},
                    "token": "${message.token}"
                }
            }
                """.trimIndent()
            }

            is WebSocketMessage.UserWaitingRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "token": "${message.token}"
                }
            }
                """.trimIndent()
            }

            is WebSocketMessage.UserCallRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "token": "${message.token}"
                }
            }
                """.trimIndent()
            }

            is WebSocketMessage.UserToDropOffRequest -> {
                """
            {
                "action": "${message.action}",
                "payload": {
                    "userId": ${message.userId},
                    "token": "${message.token}"
                }
            }
                """.trimIndent()
            }

            else -> encodeToString(message)
        }
    }
}