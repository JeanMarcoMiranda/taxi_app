package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.UserDataRepository

class SaveLocalUserUseCase (private val userDataRepository: UserDataRepository) {
    suspend operator fun invoke(user: User) {
        userDataRepository.saveUser(user)
    }
}
