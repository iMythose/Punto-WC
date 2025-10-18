package com.example.puntowc

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.puntowc.navigation.Screen
import com.example.puntowc.ui.MapScreen
import com.example.puntowc.ui.OnboardingScreen
import com.example.puntowc.viewmodel.AuthViewModel

@Composable
fun PuntoWcApp() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()

    val startDestination = if (authViewModel.isUserAuthenticated()) {
        Screen.Map.route
    } else {
        Screen.Onboarding.route
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(route = Screen.Onboarding.route) {
            OnboardingScreen(navController = navController)
        }

        composable(route = Screen.Map.route) {
            // Pasamos el NavController aunque MapScreen no lo use directamente,
            // no causa problemas.
            MapScreen(navController = navController)
        }
    }
}



