package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.presentation.ui.viewmodel.LoginViewModel
import com.jmiranda.td_app.presentation.ui.viewmodel.WebSocketViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val presentationModule = module {
    viewModel { // Usa viewModel{} para ViewModels
        WebSocketViewModel(
            connectUseCase = get(),
            sendMessageUseCase = get(),
            observeMessagesUseCase = get(),
            observeStatusUseCase = get(),
            signInUseCase = get()
            // disconnectUseCase = get() // Si lo inyectas
        )
    }

    viewModel {
        LoginViewModel(
            signInUseCase = get(),
            observeStatusUseCase = get(),
            observeMessagesUseCase = get(),
            connectToWebSocketUseCase = get()
        )
    }
}
