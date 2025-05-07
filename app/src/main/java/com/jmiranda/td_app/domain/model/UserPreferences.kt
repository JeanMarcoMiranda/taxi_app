package com.jmiranda.td_app.domain.model

data class UserPreferences(
    val theme: Theme,
    val language: Language
)

enum class Theme {
    LIGHT, DARK, SYSTEM
}

enum class Language {
    ENGLISH, SPANISH
}