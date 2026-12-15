package com.usj.petcare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.usj.petcare.ui.PetCareApp
import com.usj.petcare.ui.theme.PetCareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Opened from a reminder notification: go straight to Today's care.
        val openToday = savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_TODAY, false)
        setContent {
            PetCareTheme {
                PetCareApp(openToday = openToday)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_TODAY = "com.usj.petcare.OPEN_TODAY"
    }
}
