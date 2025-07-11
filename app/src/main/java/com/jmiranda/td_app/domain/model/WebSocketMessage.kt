package com.jmiranda.td_app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

fun WebSocketMessage.UserService.ServicePayload.formatFullAddress(): String {
    val parts = listOf(
        clientPickupAddress,
        clientPickupCity,
        clientPickupCountry,
        clientPickupZip
    ).filter { it.isNotBlank() }

    return parts.joinToString(", ")
}

sealed class WebSocketMessage {
    // Base message interface
    sealed interface Message {
        val action: String
    }

    // Authentication message (Agregar @Serializable si se deserializa, aunque las peticiones salientes no suelen necesitarlo)
    @Serializable
    data class SignInRequest(
        val login: String,
        val password: String
    ) : Message {
        override val action: String = "signin"
    }

    @Serializable
    data class RegisterConnectionRequest(
        val token : String
    ) : Message {
        override val action: String = "register.connection"
    }

    @Serializable
    data class RegisterConnectionSuccessResponse(
        val status: Int,
        val data: String
    ) : Message {
        override val action: String = "register_connection_success_response"
    }

    @Serializable
    data class InvalidTokenResponse(
        val status: Int,
        val error: String
    ): Message {
        override val action: String = "invalid_token_response"
    }

    // Authentication response - ¡Necesita @Serializable!
    @Serializable
    data class SignInResponse(
        val status: Int,
        val data: UserData
    ) : Message {
        override val action: String = "signin_response"

        @Serializable // ¡Clase anidada también necesita @Serializable!
        data class UserData(
            val token: String,
            val user: User
        )
    }

    @Serializable
    data class ConnectionResponse(
        val status: Int,
        val data: ConnectionData
    ) : Message {
        override val action: String = "connection_response"

        @Serializable
        data class ConnectionData(
            val message: User
        )
    }

    @Serializable
    data class ServiceResponse(
        val status: Int,
        val data: ServiceData
    ) : Message {
        override val action: String = "service.response"

        @Serializable
        data class ServiceData(
            val message: ServiceMessage
        )

        @Serializable
        data class ServiceMessage(
            val userId: Int,
            val serviceId: Int
        )
    }

    @Serializable
    data class InvalidCredentialsResponse(
        val error: String
    ): Message {
       override val action: String = "connection_error"
    }


    @Serializable
    data class ServiceHistoryResponse(
        val status: Int,
        val data: ServiceData
    ) : Message {
        override val action: String = "user.history.response"

        @Serializable
        data class ServiceData(
            val message: List<ServiceHistoryMessage>
        )

        @Serializable
        data class ServiceHistoryMessage(
            val service_number: String,
            val id_service: Int,
            val taxi_number: String,
            val service_date: String,
            val service_time: String,
            val service_status: String
        )
    }

    @Serializable
    data class ServiceCanceledResponse(
        val payload: ServiceCanceledData
    ): Message {

        override val action: String = "user.event.cancel.service"

        @Serializable
        data class ServiceCanceledData(
            val userId: Int,
            val serviceId: Int
        )
    }

    // User online status (Agregar @Serializable si se deserializa)
    @Serializable
    data class UserOnlineRequest(
        val userId: Int,
        val token: String
    ) : Message {
        override val action: String = "user.online"
    }

    @Serializable
    data class UserOfflineRequest(
        val userId: Int,
        val token: String
    ) : Message {
        override val action: String = "user.offline"
    }

    // Ping message (Agregar @Serializable si se deserializa)
    @Serializable
    object PingRequest : Message {
        override val action: String = "ping"
    }

    // Service History
    @Serializable
    data class ServiceHistoryRequest(
        val userId: Int,
        val token: String
    ): Message {
        override val action: String = "user.history"
    }

    // Location update (Agregar @Serializable si se deserializa)
    @Serializable
    data class LocationUpdateRequest(
        val userId: Int,
        val latitude: Double,
        val longitude: Double,
        val token: String
    ) : Message {
        override val action: String = "location.update"
    }

    @Serializable
    data class UserToPickupRequest(
        val serviceId: Int,
        val userId: Int,
        val token: String
    ) : Message {
        override val action: String = "user.topickup"
    }

    @Serializable
    data class UserWaitingRequest(
        val userId: Int,
        val token: String
    ) : Message {
        override val action: String = "user.waiting"
    }

    @Serializable
    data class UserCallRequest(
        val userId: Int,
        val token: String
    ) : Message {
        override val action: String = "user.call"
    }

    @Serializable
    data class UserToDropOffRequest(
        val userId: Int,
        val token: String
    ) : Message {
        override val action: String = "user.todropoff"
    }

    @Serializable
    data class UserService(
        val payload: ServicePayload
    ) : Message {
        override val action: String = "user.event.send.service"

        @Serializable
        data class ServicePayload(
            val userId: Int,
            val serviceId: Int,
            val clientName: String,
            val clientPhone: String,
            val clientPickupAddress: String,
            val clientPickupCity: String,
            val clientPickupZip: String,
            val clientPickupCountry: String
        )
    }

    // Generic response - Modificada para manejar errores y datos genéricos
    @Serializable // ¡Aquí está la clave para que se pueda deserializar!
    data class GenericResponse(
        val status: Int,
        val data: Map<String, JsonElement>? = null, // Ahora usa JsonElement, que Kotlinx Serialization puede manejar
        val error: String? = null // Campo opcional para el mensaje de error
    ) : Message {
        // Nota: Las respuestas de error del servidor pueden no tener el campo "action".
        // Sin embargo, la interfaz 'Message' lo requiere. Si todas las respuestas
        // (éxito y error) del servidor tienen un campo "action", este valor por defecto
        // está bien. Si las respuestas de error NUNCA tienen "action", puede que necesites
        // un enfoque más avanzado de deserialización (como usar un JsonContentPolymorphicSerializer)
        // o que tu interfaz 'Message' no sea la adecuada para todas las respuestas.
        // Por ahora, mantenemos el action para cumplir la interfaz.
        override val action: String = "generic_response"
    }
}