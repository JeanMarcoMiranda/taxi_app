package com.jmiranda.td_app

import android.app.Application
import android.os.StrictMode
import android.util.Log
import com.jmiranda.td_app.core.di.appModule
import com.jmiranda.td_app.core.di.dataModule
import com.jmiranda.td_app.core.di.domainModule
import com.jmiranda.td_app.core.di.presentationModule
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class TaxiDriverApplication : Application() {
    private val TAG = "TaxiDriverApplication"

    // Inject repository and scope
    private val webSocketRepository: WebSocketRepository by inject()
    private val applicationScope: CoroutineScope by inject()

    override fun onCreate() {
        super.onCreate()

        // Initialize koin
        startKoin {
            androidLogger()
            androidContext(this@TaxiDriverApplication)
            modules(appModule, dataModule, domainModule, presentationModule)
        }

        initializeWebSocket()
    }

    private fun initializeWebSocket() {
        applicationScope.launch {
            try {
                Log.d(TAG, "Initializing WebSocket connection")
                webSocketRepository.connect()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize WebSocket", e)
            }
        }
    }

    override fun onTerminate() {
        // Disconnect WebSocket when app terminates
        applicationScope.launch {
            webSocketRepository.disconnect()
        }
        super.onTerminate()
    }
}