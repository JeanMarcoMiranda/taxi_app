package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.AuthRepository

class SaveLocalTokenUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(token: String) {
        authRepository.saveToken(token)
    }
}
