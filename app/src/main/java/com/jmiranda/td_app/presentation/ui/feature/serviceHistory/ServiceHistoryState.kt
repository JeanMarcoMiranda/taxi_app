package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

import com.jmiranda.td_app.domain.model.WebSocketMessage

data class ServiceHistoryState(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val serviceHistory: List<WebSocketMessage.ServiceHistoryResponse.ServiceHistoryMessage>? = null
)