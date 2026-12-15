package com.usj.petcare.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.usj.petcare.ui.navigation.PetCareNavHost

@Composable
fun PetCareApp(openToday: Boolean = false) {
    val navController = rememberNavController()
    PetCareNavHost(navController = navController, openToday = openToday)
}
