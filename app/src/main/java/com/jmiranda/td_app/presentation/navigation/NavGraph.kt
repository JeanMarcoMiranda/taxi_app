package com.jmiranda.td_app.presentation.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.jmiranda.td_app.presentation.ui.feature.auth.LoginScreen

@Composable
fun TaxiNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Login
    ) {
        // Login Screen
        composable<Login> {
            LoginScreen()
        }

        // Dashboard Screen
        composable<Dashboard> {
            Text("DashBoard")
        }

        // Service Screen
        composable<Service> { backStackEntry ->
            Text("Service")
        }

        // History Screen
        composable<History> {
            Text("History")
        }
    }
}