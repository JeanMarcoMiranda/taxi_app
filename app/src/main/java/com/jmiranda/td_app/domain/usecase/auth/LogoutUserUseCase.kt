package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.WebSocketRepository

class LogoutUserUseCase(private val repository: WebSocketRepository) {
    suspend operator fun invoke() {
        repository.logout()
    }
}
