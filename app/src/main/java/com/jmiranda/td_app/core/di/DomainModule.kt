package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.domain.usecase.auth.GetAuthTokenUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetCurrentUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetIsLoggedInUseCase
import com.jmiranda.td_app.domain.usecase.auth.GetIsTokenValidUseCase
import com.jmiranda.td_app.domain.usecase.auth.LogoutUserUseCase
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalTokenUseCase
import com.jmiranda.td_app.domain.usecase.auth.SaveLocalUserUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.DisconnectWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.IsConnectedUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveConnectionStateUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import kotlinx.io.discardingSink
import org.koin.dsl.module

val domainModule = module {
    // Provee los Use Cases que dependen del WebSocketRepository
    factory { ConnectWebSocketUseCase(repository = get()) }
    factory { DisconnectWebSocketUseCase(repository = get()) }
    factory { IsConnectedUseCase(get()) }
    factory { ObserveMessagesUseCase(get()) }
    factory { ObserveConnectionStateUseCase(get()) }
    factory { SendMessageUseCase(repository = get()) }

    // User State
    factory { LogoutUserUseCase(tokenRepository = get(), userRepository = get()) }
    factory { SaveLocalUserUseCase(userDataRepository = get()) }
    single { GetCurrentUserUseCase(userDataRepository = get()) }
    factory { SaveLocalTokenUseCase(tokenRepository = get()) }
    single { GetIsLoggedInUseCase(tokenRepository = get()) }
    single { GetIsTokenValidUseCase(tokenRepository = get()) }
    single { GetAuthTokenUseCase(tokenRepository = get()) }
}