package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.model.LoginRequestPayload
import com.jmiranda.td_app.domain.repository.WebSocketRepository

// Caso de Uso para iniciar sesión
// Recibe la entidad de login del Dominio y la envía al repositorio
class SignInUseCase(private val repository: WebSocketRepository) {
    suspend operator fun invoke(loginPayload: LoginRequestPayload) {
        // Formatear la entidad a la string JSON esperada por el backend
        // NOTA: Idealmente, esta serialización/formateo debería vivir en la capa de Datos
        // donde se conoce el formato específico del backend.
        // Sin embargo, para simplificar, la hacemos aquí o en la capa de Datos justo antes de enviar.
        // Moveremos esto a la capa de Datos para adherirnos mejor a la arquitectura limpia.

        // El caso de uso solo llamará al repositorio para enviar el payload.
        // La serialización se hará en la capa de Datos.
        repository.sendLoginMessage(loginPayload) // Necesitamos añadir este método al repositorio
    }
}