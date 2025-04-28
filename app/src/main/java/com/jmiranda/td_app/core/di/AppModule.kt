package com.jmiranda.td_app.core.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import org.koin.dsl.module


val appModule = module {
    // Provide the application CoroutineScope with SupervisorJob
    single {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    // Provide Ktor HTTP Client with WebSocket support
    single {
        HttpClient(CIO) {
            install(WebSockets)
            install(Logging) {
                level = LogLevel.ALL
            }
            install(ContentNegotiation) { // Cambiado de JsonFeature a ContentNegotiation
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
        }
    }

    // Provide JSON serializer
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}