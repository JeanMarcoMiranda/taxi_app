package com.jmiranda.td_app.domain.model

import kotlinx.serialization.Serializable

@Serializable // ¡Clase anidada también necesita @Serializable!
data class User(
    val id: Int,
    val name: String,
    val lastname: String,
    val username: String,
    val email: String,
    val account_status: String,
    val presence_status: String,
    val is_admin: Boolean,
    val created_at: String,
    val make: String?,
    val model: String?,
    val color: String?,
    val plate: String?,
    val number: String?,
    val latitude: Double?,
    val longitude: Double?
)
