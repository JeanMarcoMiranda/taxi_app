package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.domain.usecase.auth.SignInUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ConnectToWebSocketUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketMessagesUseCase
import com.jmiranda.td_app.domain.usecase.websocket.ObserveWebSocketStatusUseCase
import com.jmiranda.td_app.domain.usecase.websocket.SendMessageUseCase
import org.koin.dsl.module

val domainModule = module {

    // Provee los Use Cases que dependen del WebSocketRepository
    factory { ConnectToWebSocketUseCase(repository = get()) }
    factory { SendMessageUseCase(repository = get()) }
    factory { ObserveWebSocketMessagesUseCase(repository = get()) }
    factory { ObserveWebSocketStatusUseCase(repository = get()) }
    factory { SignInUseCase(repository = get()) }
}