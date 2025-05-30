package com.jmiranda.td_app.presentation.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.jmiranda.td_app.presentation.ui.LocalIsLoggedIn
import com.jmiranda.td_app.presentation.ui.feature.login.LoginScreen
import com.jmiranda.td_app.presentation.ui.feature.onboarding.OnboardingScreen
import com.jmiranda.td_app.presentation.ui.feature.dashboard.DashboardScreen
import com.jmiranda.td_app.presentation.ui.feature.serviceHistory.ServiceHistoryScreen

@Composable
fun AppNavHost(navController: NavHostController) {
    val isLoggedIn = LocalIsLoggedIn.current

    NavHost(
        navController = navController,
        startDestination = Onboarding
    ) {
        // OnBoarding
        composable<Onboarding> {
            OnboardingScreen(
                onNavigateToMain = {
                    if(isLoggedIn) {
                        navController.navigate(Dashboard)
                    } else {
                        navController.navigate(Login)
                    }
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
                onNavigateToOnboarding = {
                    navController.navigate(Onboarding) {
                        popUpTo(navController.graph.startDestinationId) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }

        // History Screen
        composable<History> {
            ServiceHistoryScreen()
        }
    }
}

