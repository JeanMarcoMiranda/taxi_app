package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.AuthRepository

class SaveLocalUserUseCase (private val authRepository: AuthRepository) {
    suspend operator fun invoke(user: User) {
        authRepository.saveUser(user)
    }
}
