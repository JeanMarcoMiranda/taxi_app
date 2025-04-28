package com.jmiranda.td_app.presentation.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.jmiranda.td_app.presentation.ui.feature.login.LoginScreen
import com.jmiranda.td_app.presentation.ui.feature.onboarding.OnboardingScreen
import com.jmiranda.td_app.presentation.ui.view.DashboardScreen

@Composable
fun TaxiNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Onboarding
    ) {
        // OnBoarding
        composable<Onboarding> {
            OnboardingScreen(
                onNavigateToMain = {
                    navController.navigate(Login)
                }
            )
        }

        // Login Screen
        composable<Login> {
            LoginScreen(navController)
        }

        // Dashboard Screen
        composable<Dashboard> {
            DashboardScreen(
                isOnline = true,
                onDrawerItemClicked = {},
                onFabOptionSelected = {},
            )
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