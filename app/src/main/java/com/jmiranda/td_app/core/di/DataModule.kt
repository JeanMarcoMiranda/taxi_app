package com.jmiranda.td_app.core.di

import androidx.datastore.preferences.preferencesDataStore
import com.jmiranda.td_app.data.mapper.UserMapper
import com.jmiranda.td_app.data.repository.PreferencesRepositoryImpl
import com.jmiranda.td_app.data.repository.TokenRepositoryImpl
import com.jmiranda.td_app.data.repository.UserDataRepositoryImpl
import com.jmiranda.td_app.data.repository.WebSocketRepositoryImpl
import com.jmiranda.td_app.data.source.local.preferences.PreferencesLocalDataSource
import com.jmiranda.td_app.data.source.local.token.TokenLocalDataSource
import com.jmiranda.td_app.data.source.local.user.UserLocalDataSource
import com.jmiranda.td_app.data.source.remote.WebSocketDataSource
import com.jmiranda.td_app.domain.repository.PreferencesRepository
import com.jmiranda.td_app.domain.repository.TokenRepository
import com.jmiranda.td_app.domain.repository.UserDataRepository
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dataModule = module {
    // Provide WebSocket data source
    single {
        WebSocketDataSource(
            client = get(),
//            baseUrl = "ws://192.168.1.33:3000",
//            baseUrl = "wss://api.urbanridepremium.com",
            baseUrl = "https://td-api-m7vp.onrender.com/",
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
    single { PreferencesLocalDataSource(context = androidContext()) }

    // Provide WebSocket repository
    single<WebSocketRepository> {
        WebSocketRepositoryImpl(webSocketDataSource = get())
    }

    // Preferences and user data
    single<UserDataRepository> {
        UserDataRepositoryImpl(
            userDataSource = get()
        )
    }
    single<TokenRepository> {
        TokenRepositoryImpl(
            tokenDataSource = get()
        )
    }
    single<PreferencesRepository> {
        PreferencesRepositoryImpl(
            preferencesDataSource = get()
        )
    }
}