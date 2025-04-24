package com.jmiranda.td_app.domain.model

data class Message(
    val text: String,
    val timestamp: Long,
    val isSentByMe: Boolean
)