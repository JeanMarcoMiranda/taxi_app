package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.TokenRepository
import kotlinx.coroutines.flow.Flow

class GetIsTokenValidUseCase (
    private val tokenRepository: TokenRepository
){
    operator fun invoke(): Flow<Boolean> = tokenRepository.isTokenValid
}