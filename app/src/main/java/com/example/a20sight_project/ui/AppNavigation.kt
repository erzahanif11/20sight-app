package com.example.a20sight_project.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // Nanti kita akan mengganti string routing dengan enum atau tipe yang lebih type-safe (seperti di Navigation Compose terbaru)
    // Untuk saat ini kita gunakan string biasa agar lebih sederhana dipahami.

    NavHost(navController = navController, startDestination = "onboarding") {
        composable("onboarding") {
            OnboardingScreen(
                onGetStartedClick = {
                    // Berpindah ke dashboard dan menghapus onboarding dari stack (agar jika back tidak balik ke onboarding)
                    navController.navigate("dashboard") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }
        
        composable("dashboard") {
            DashboardScreen(
                onSettingsClick = {
                    // Sementara belum dibuat file-nya, kita tidak pindah kemana-mana atau Anda bisa panggil navController.navigate("settings")
                }
            )
        }
    }
}
