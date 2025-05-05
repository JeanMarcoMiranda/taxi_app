package com.jmiranda.td_app.presentation.ui.common.drawer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jmiranda.td_app.presentation.ui.navigation.AppDestination
import com.jmiranda.td_app.presentation.ui.navigation.Dashboard
import com.jmiranda.td_app.presentation.ui.navigation.History
import com.jmiranda.td_app.R
import com.jmiranda.td_app.presentation.ui.common.LanguageSelector

// Clase auxiliar para los elementos del menú
data class MenuItem(
    val title: String,
    val icon: ImageVector,
    val route: AppDestination
)

@Composable
fun DrawerContent(
    currentRoute: AppDestination?,
    onDestinationClicked: (route: AppDestination) -> Unit,
    onLogout: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .padding(16.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium
            )
            LanguageSelector()
        }
        Spacer(modifier = Modifier.height(24.dp))

        // Lista de elementos del menú
        val menuItems = listOf(
            MenuItem(
                title = stringResource(R.string.dashboard),
                icon = Icons.Default.Home,
                route = Dashboard
            ),
            MenuItem(
                title = stringResource(R.string.history),
                icon = Icons.Default.History,
                route = History
            ),
        )

        menuItems.forEach { item ->
            NavigationDrawerItem(
                icon = { Icon(item.icon, contentDescription = item.title) },
                label = { Text(item.title) },
                selected = currentRoute == item.route,
                onClick = {
                    onDestinationClicked(item.route)
                    onCloseDrawer()
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Espacio flexible para empujar el botón hacia abajo
        Spacer(modifier = Modifier.weight(1f))

        // Botón de Logout
        Button(
            onClick = {
                onLogout()
                onCloseDrawer()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.errorContainer)
        ) {
            Text(stringResource(R.string.logout))
        }
    }
}