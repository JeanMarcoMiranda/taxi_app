package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.data.mapper.UserMapper
import com.jmiranda.td_app.data.repository.AuthRepositoryImpl
import com.jmiranda.td_app.data.repository.WebSocketRepositoryImpl
import com.jmiranda.td_app.data.source.local.token.TokenLocalDataSource
import com.jmiranda.td_app.data.source.local.user.UserLocalDataSource
import com.jmiranda.td_app.data.source.remote.WebSocketDataSource
import com.jmiranda.td_app.domain.repository.AuthRepository
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dataModule = module {
    // Provide WebSocket data source
    single {
        WebSocketDataSource(
            client = get(),
//            baseUrl = "ws://192.168.1.33:3000",
            baseUrl = "wss://td-api-production.up.railway.app/",
            json = get(),
            scope = get(),
        )
    }

    // Mappers
    single {
        UserMapper()
    }

    // Datasources
    single { TokenLocalDataSource(androidContext()) }
    single { UserLocalDataSource(context = androidContext(), userMapper = get()) }

    // Provide WebSocket repository
    single<WebSocketRepository> {
        WebSocketRepositoryImpl(webSocketDataSource = get())
    }

    // Provide Auth state
    single<AuthRepository> {
        AuthRepositoryImpl(
            tokenDataSource = get(),
            userDataSource = get()
        )
    }
}