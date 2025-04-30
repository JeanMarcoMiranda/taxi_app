package com.jmiranda.td_app.presentation.ui.common.drawer

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.navigation.NavigationManager
import kotlinx.coroutines.launch

@Composable
fun AppDrawer(
    navigationManager: NavigationManager,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    val currentRoute = navigationManager.currentRoute()
    val shouldShowDrawer = navigationManager.shouldShowDrawer()

    val drawerState = LocalDrawerState.current
    val scope = rememberCoroutineScope()

    if (shouldShowDrawer) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    DrawerContent(
                        currentRoute = currentRoute,
                        onDestinationClicked = { route ->
                            navigationManager.navigateTo(route)
                        },
                        onCloseDrawer = {
                            scope.launch {
                                drawerState.close()
                            }
                        },
                        onLogout = onLogout
                    )
                }
            },
            content = content
        )
    } else {
        content()
    }
}