package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.TokenRepository

class SaveLocalTokenUseCase(private val tokenRepository: TokenRepository) {
    suspend operator fun invoke(token: String) {
        tokenRepository.saveToken(token)
    }
}
