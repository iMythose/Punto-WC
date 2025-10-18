package com.example.puntowc.navigation

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding_screen")
    object Map : Screen("map_screen")
    object AddBathroom : Screen("add_bathroom_screen")
}

