package com.jmiranda.td_app

import android.app.Application
import com.jmiranda.td_app.core.di.dataModule
import com.jmiranda.td_app.core.di.domainModule
import com.jmiranda.td_app.core.di.presentationModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class TaxiDriverApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@TaxiDriverApplication)
            modules(dataModule,domainModule, presentationModule)
        }
    }
}