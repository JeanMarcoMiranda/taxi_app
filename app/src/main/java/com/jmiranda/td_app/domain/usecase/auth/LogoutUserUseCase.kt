package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.TokenRepository
import com.jmiranda.td_app.domain.repository.UserDataRepository

class LogoutUserUseCase(
    private val userRepository: UserDataRepository,
    private val tokenRepository: TokenRepository
) {
    suspend operator fun invoke() {
        userRepository.clearUser()
        tokenRepository.clearToken()
    }
}
