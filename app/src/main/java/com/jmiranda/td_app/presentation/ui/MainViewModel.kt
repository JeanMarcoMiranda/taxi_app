package com.jmiranda.td_app.presentation.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import com.jmiranda.td_app.presentation.ui.navigation.Login
import com.jmiranda.td_app.presentation.ui.navigation.Onboarding
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val webSocketRepository: WebSocketRepository
) : ViewModel() {
    // Exponer el usuario actual con un valor inicial
    val currentUser: StateFlow<User?> = webSocketRepository.currentUser
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L), // Para detener el flujo después de 5 segundos de inactividad
            initialValue = null // Valor inicial hasta que el flujo emita algo
        )

    // Exponer el estado de autenticación con un valor inicial
    val isLoggedIn: StateFlow<Boolean> = webSocketRepository.isLoggedIn
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false // Valor inicial hasta que el flujo emita algo
        )

    // Exponer el token actual como StateFlow con un valor inicial
    val authToken: StateFlow<String?> = webSocketRepository.authToken
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null // Valor inicial hasta que el flujo emita algo
        )

    private val _isDrawerEnabled = mutableStateOf(true)
    val isDrawerEnabled: Boolean by _isDrawerEnabled

    // Función para actualizar el estado basado en la ruta actual
    fun updateDrawerStateBasedOnRoute(currentRoute: String?) {
        // Define aquí las rutas donde el drawer NO debe estar habilitado
        val routesToDisableDrawer = listOf(
            Onboarding::class.java.name, // O la representación string de la ruta de Onboarding
            Login::class.java.name // O la representación string de la ruta de Login
            // Puedes añadir Service, etc.
        )
        // Nota: Obtener la representación string exacta de la ruta de tus objetos serializables
        // a veces requiere crear una instancia temporal o depender de cómo Navigation genera la ruta.
        // Una alternativa robusta es comparar contra la ruta string exacta esperada.
        // Ejemplo: si Login serializa a "com.your_app_name.navigation.Login", compara contra eso.
        // Una forma más segura es tener una función de utilidad que te dé la ruta string
        // exacta para cada objeto serializable.
        // Para este ejemplo, usaremos una comparación simple asumiendo que la ruta string
        // es el nombre calificado de la clase/objeto. Deberías verificar esto en tiempo de ejecución.

        // Una forma más fiable es obtener la ruta string de un objeto serializable
        // Navigation Compose internamente genera la ruta string.
        // Podrías necesitar una función de mapeo simple o verificar cómo se serializan tus rutas
        // a strings.

        // Ejemplo más robusto:
        val currentDestinationString = currentRoute?.split("?")?.firstOrNull() // Ignora argumentos si los hay
        val disable = when (currentDestinationString) {
            Onboarding::class.java.name -> true
            Login::class.java.name -> true
            // Puedes añadir otras rutas donde quieras deshabilitar el drawer
            // Service::class.java.name -> true // Si tampoco quieres el drawer en Service
            else -> false
        }
        _isDrawerEnabled.value = !disable
    }

    // Podrías añadir lógica aquí si necesitas que el ViewModel abra/cierre el drawer
    // pero generalmente esa interacción se maneja mejor en el Composable usando rememberDrawerState
}