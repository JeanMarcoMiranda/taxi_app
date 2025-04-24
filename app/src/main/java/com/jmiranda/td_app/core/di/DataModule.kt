package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.data.repository.WebSocketRepositoryImpl
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

// Define un ApplicationScope para operaciones de larga duración
val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

val dataModule = module {
    // Provee el ApplicationScope
    single { applicationScope }

    // Provee una instancia única del HttpClient de Ktor
    single {
        HttpClient(OkHttp) {
            install(WebSockets) {
                pingIntervalMillis = 20_000
            }
        }
    }

    // Provee la implementación concreta del repositorio
    // Usamos single aquí si queremos que la conexión persista mientras la app esté viva
    single<WebSocketRepository> { // Importante: proveer la interfaz, no la implementación
        WebSocketRepositoryImpl(
            client = get(), // Inyecta el HttpClient único
            applicationScope = get() // Inyecta el ApplicationScope
        )
    }
}