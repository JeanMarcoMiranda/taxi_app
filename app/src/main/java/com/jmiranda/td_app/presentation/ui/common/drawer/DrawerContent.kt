package com.jmiranda.td_app.presentation.ui.common.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.presentation.navigation.AppDestination
import com.jmiranda.td_app.presentation.navigation.Dashboard
import com.jmiranda.td_app.presentation.navigation.History

// Definición de un item para el Drawer (podría ser la misma Screen o una clase específica si necesitas más datos)
data class DrawerItem(
    val route: AppDestination,
    val title: String,
    val icon: ImageVector
)

@Composable
fun DrawerContent(
    items: List<DrawerItem>,
    // Callback que se ejecutará cuando se haga clic en un item
    onItemClick: (DrawerItem) -> Unit
) {
    // Encabezado del Drawer (opcional)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp), // Espacio arriba y abajo del encabezado
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Puedes añadir un icono grande, texto, etc.
        Icon(
            imageVector = Icons.Default.Home, // Ejemplo de icono
            contentDescription = "App Icon",
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("Mi Aplicación", style = MaterialTheme.typography.titleLarge)
    }

    HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

    // Lista de items del Drawer
    items.forEach { item ->
        NavigationDrawerItem(
            icon = { Icon(item.icon, contentDescription = null) },
            label = { Text(item.title) },
            selected = false, // La selección se maneja desde fuera si es necesario resaltar el item actual
            onClick = { onItemClick(item) }, // Llama al callback al hacer clic
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
    }
}

@Preview
@Composable
fun PreviewDrawerContent() {
    val sampleItems = listOf(
        DrawerItem(Dashboard, "Dashboard", Icons.Default.Home),
        DrawerItem(History, "Historial", Icons.Default.History)
    )
    DrawerContent(items = sampleItems, onItemClick = {})
}