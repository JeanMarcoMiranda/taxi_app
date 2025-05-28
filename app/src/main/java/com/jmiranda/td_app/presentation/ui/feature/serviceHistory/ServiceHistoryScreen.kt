package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.jmiranda.td_app.presentation.ui.LocalDrawerState
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.components.ServiceHistoryTopBar
import kotlinx.coroutines.launch


@Composable
fun ServiceHistoryScreen() {
    val drawerState = LocalDrawerState.current
    val scope = rememberCoroutineScope()


    Scaffold(
        topBar = {
            ServiceHistoryTopBar {
                scope.launch {
                    drawerState.apply {
                        if (isClosed) open() else close()
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "History",
                fontSize = 24.sp
            )
        }
    }
}