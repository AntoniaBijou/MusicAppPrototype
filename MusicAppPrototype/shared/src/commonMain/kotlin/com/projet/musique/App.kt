package com.projet.musique

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.projet.musique.features.auth.AuthScreen

@Composable
fun App() {
    MaterialTheme {
        AuthScreen()
    }
}