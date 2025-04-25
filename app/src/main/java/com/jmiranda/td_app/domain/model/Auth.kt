package com.jmiranda.td_app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestWrapper(
    val action: String,
    val payload: LoginRequestPayload
)

// Entidad pura de Kotlin para la solicitud de login
@Serializable // Usa @Serializable para que Kotlinx Serialization pueda manejarla
data class LoginRequestPayload(
    val login: String,
    val password: String
)

// Entidades para la respuesta exitosa
@Serializable
data class User(
    val id: Int,
    val name: String,
    val lastname: String,
    val username: String,
    val email: String,
    // ... otros campos del usuario que necesites
)

@Serializable
data class LoginResponseData(
    val token: String,
    val user: User
)

// Wrapper para la estructura de la respuesta JSON (Dominio no debería conocer la estructura exacta del JSON,
// pero para mapeo simple desde Data, es útil tener una representación)
// NOTA: En una arquitectura muy estricta, este wrapper podría estar en la capa de Datos y mapearse a entidades más simples del Dominio.
// Para este ejemplo "no muy complejo", lo ponemos aquí para facilitar el mapeo.
@Serializable
data class WebSocketLoginResponseWrapper(
    val status: Int,
    val data: LoginResponseData? = null, // Nullable en caso de error
    val error: String? = null // Campo de error si el backend lo proporciona así
)