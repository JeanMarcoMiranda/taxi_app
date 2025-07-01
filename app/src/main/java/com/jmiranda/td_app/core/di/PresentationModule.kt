package com.jmiranda.td_app.core.di

import com.jmiranda.td_app.presentation.ui.MainViewModel
import com.jmiranda.td_app.presentation.ui.feature.dashboard.DashboardViewModel
import com.jmiranda.td_app.presentation.ui.feature.login.LoginViewModel
import com.jmiranda.td_app.presentation.ui.feature.onboarding.OnboardingViewModel
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.ServiceHistoryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val presentationModule = module {
    viewModel {
        LoginViewModel(
            connectWebSocketUseCase = get(),
            isConnectedUseCase = get(),
            observeMessagesUseCase = get(),
            observeConnectionStateUseCase = get(),
            sendMessageUseCase = get(),
            disconnectWebSocketUseCase = get(),
            saveUserLocal = get(),
            saveTokenLocal = get()
        )
    }

    viewModel {
        OnboardingViewModel(
            observeConnectionStateUseCase = get(),
            connectWebSocketUseCase = get(),
            sendMessageUseCase = get(),
            observeMessagesUseCase = get(),
            logOutUseCase = get(),
            saveLocalUserUseCase = get(),
            getCurrentUserUseCase = get()
        )
    }

    viewModel {
        DashboardViewModel(
            observeConnectionStateUseCase = get(),
            observeMessagesUseCase = get(),
            isConnectedUseCase = get(),
            sendMessageUseCase = get(),
            saveLocalUser = get(),
            logoutUseCase = get(),
            getCurrentUserUseCase = get()
        )
    }

    viewModel {
        MainViewModel(
            getCurrentUserUseCase = get(),
            getIsLoggedInUseCase = get(),
            getAuthTokenUseCase = get(),
            logoutUseCase = get(),
            isConnectedUseCase = get(),
            sendMessageUseCase = get(),
            saveLocalUserUseCase = get()
        )
    }

    viewModel {
        ServiceHistoryViewModel(
            observeConnectionStateUseCase = get(),
            observeMessagesUseCase = get(),
            isConnectedUseCase = get(),
            sendMessageUseCase = get()
        )
    }
}
