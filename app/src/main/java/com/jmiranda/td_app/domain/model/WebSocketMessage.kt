package com.jmiranda.td_app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

sealed class WebSocketMessage {
    // Base message interface
    interface Message {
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

        @Serializable // ¡Clase anidada también necesita @Serializable!
        data class User(
            val id: Int,
            val name: String,
            val lastname: String,
            val username: String,
            val email: String,
            val account_status: String,
            val presence_status: String,
            val is_admin: Boolean,
            val created_at: String,
            val make: String?,
            val model: String?,
            val color: String?,
            val plate: String?,
            val number: String?,
            val latitude: Double?,
            val longitude: Double?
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

    // Ping message (Agregar @Serializable si se deserializa)
    @Serializable
    object PingRequest : Message {
        override val action: String = "ping"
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
//sealed class WebSocketMessage {
//    // Base message interface
//    interface Message {
//        val action: String
//    }
//
//    // Authentication message
//    data class SignInRequest(
//        val login: String,
//        val password: String
//    ) : Message {
//        override val action: String = "signin"
//    }
//
//    // Authentication response
//    data class SignInResponse(
//        val status: Int,
//        val data: UserData
//    ) : Message {
//        override val action: String = "signin_response"
//
//        data class UserData(
//            val token: String,
//            val user: User
//        )
//
//        data class User(
//            val id: Int,
//            val name: String,
//            val lastname: String,
//            val username: String,
//            val email: String,
//            val account_status: String,
//            val presence_status: String,
//            val is_admin: Boolean,
//            val created_at: String,
//            val make: String?,
//            val model: String?,
//            val color: String?,
//            val plate: String?,
//            val number: String?,
//            val latitude: Double?,
//            val longitude: Double?
//        )
//    }
//
//    // User online status
//    data class UserOnlineRequest(
//        val userId: Int,
//        val token: String
//    ) : Message {
//        override val action: String = "user.online"
//    }
//
//    // Ping message
//    object PingRequest : Message {
//        override val action: String = "ping"
//    }
//
//    // Location update
//    data class LocationUpdateRequest(
//        val userId: Int,
//        val latitude: Double,
//        val longitude: Double,
//        val token: String
//    ) : Message {
//        override val action: String = "location.update"
//    }
//
//    // Generic response
//    data class GenericResponse(
//        val status: Int,
//        val data: Map<String, Any>? = null
//    ) : Message {
//        override val action: String = "generic_response"
//    }
//}