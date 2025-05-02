package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.AuthRepository

class LogoutUserUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke() {
        authRepository.logout()
    }
}
