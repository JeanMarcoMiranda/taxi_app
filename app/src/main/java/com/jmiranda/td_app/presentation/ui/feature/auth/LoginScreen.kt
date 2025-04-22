package com.jmiranda.td_app.presentation.ui.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.R
import com.jmiranda.td_app.presentation.ui.theme.TDAPPTheme

@Composable
fun LoginScreen(
    onLoginClick: () -> Unit = {}, // Acción al hacer clic en Login
) {
    // Estado local para los campos de texto (aunque no tienen lógica, necesitamos el estado para que Compose funcione)
    var emailOrUsername by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisibility by remember { mutableStateOf(false) } // Estado para mostrar/ocultar contraseña

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues) // Aplica el padding del Scaffold
                .padding(horizontal = 24.dp), // Padding horizontal para el contenido principal
            horizontalAlignment = Alignment.CenterHorizontally, // Centra los elementos horizontalmente
            verticalArrangement = Arrangement.Center // Centra el contenido verticalmente en la pantalla
        ) {
            // Área para el logo o un título grande
            // Puedes reemplazar esto con un Image Composable si tienes un logo
            Text(
                text = stringResource(id = R.string.app_name), // Usa un recurso de string para el nombre de la app
                style = MaterialTheme.typography.displaySmall, // Estilo de texto grande
                color = MaterialTheme.colorScheme.primary // Color primario del tema
            )

            Spacer(modifier = Modifier.height(48.dp)) // Espacio vertical

            // Campo de texto para Email o Nombre de Usuario
            OutlinedTextField(
                value = emailOrUsername,
                onValueChange = { emailOrUsername = it }, // No hay lógica real, solo actualizamos el estado
                label = { Text(stringResource(R.string.login_username_label)) }, // Etiqueta del campo
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Usuario") }, // Icono a la izquierda
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), // Tipo de teclado
                modifier = Modifier.fillMaxWidth() // Ocupa todo el ancho disponible
            )

            Spacer(modifier = Modifier.height(16.dp)) // Espacio vertical

            // Campo de texto para Contraseña
            OutlinedTextField(
                value = password,
                onValueChange = { password = it }, // No hay lógica real, solo actualizamos el estado
                label = { Text(stringResource(R.string.login_password_label)) }, // Etiqueta del campo
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password") }, // Icono a la izquierda
                // Ocultar/Mostrar contraseña
                visualTransformation = if (passwordVisibility) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = { // Icono a la derecha para mostrar/ocultar
                    val image = if (passwordVisibility) Icons.Default.Lock else Icons.Default.Add
                    val description = if (passwordVisibility) "Hide Password" else "Show Password"
                    IconButton(onClick = { passwordVisibility = !passwordVisibility }) {
                        Icon(imageVector = image, contentDescription = description)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp)) // Espacio vertical pequeño

            Spacer(modifier = Modifier.height(24.dp)) // Espacio vertical

            // Botón principal de Login
            Button(
                onClick = onLoginClick, // Usamos el callback (vacío por ahora)
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.login_button))
            }
        }
    }
}

// --- Previsualización ---
@Preview(showBackground = true)
@Composable
fun PreviewLoginScreen() {
    // Envuelve tu pantalla en el tema de tu aplicación para ver cómo se verá con tus colores y tipografía
    TDAPPTheme {
        LoginScreen()
    }
}