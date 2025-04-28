package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.data.repository.WebSocketRepositoryImpl
import com.jmiranda.td_app.data.source.remote.WebSocketDataSource
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import org.koin.dsl.module

val dataModule = module {
    // Provide WebSocket data source
    single {
        WebSocketDataSource(
            client = get(),
            baseUrl = "ws://192.168.1.33:3000",
            json = get(),
            scope = get()
        )
    }

    // Provide WebSocket repository
    single<WebSocketRepository> {
        WebSocketRepositoryImpl(webSocketDataSource = get())
    }
}