package com.projet.musique.features.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.projet.musique.features.music.MusicCatalogScreen
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(authService: AuthService = remember { AuthService() }) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var stepOtp by remember { mutableStateOf(false) }
    var tokenJwt by remember { mutableStateOf(authService.getSavedToken()) }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    // ── Session active → Catalogue musical ──────────────────────────────────
    if (tokenJwt != null) {
        MusicCatalogScreen(
            onDeconnecter = {
                authService.deconnecter()
                tokenJwt = null
                stepOtp = false
                email = ""
                password = ""
                otpCode = ""
                errorMessage = ""
            }
        )
        return
    }

    // ── Formulaire d'authentification ────────────────────────────────────────
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Prototype Connexion KMP", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        if (!stepOtp) {
            // ── Étape 1 : Email + Mot de passe ───────────────────────────────
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Adresse Email") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mot de passe") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMessage = ""
                        val res = authService.connecter(email, password)
                        isLoading = false
                        when {
                            res.necessiteOtp      -> stepOtp = true
                            res.tokenJwt != null  -> tokenJwt = res.tokenJwt
                            else                  -> errorMessage = res.message
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                Text(if (isLoading) "Connexion…" else "Se connecter")
            }
        } else {
            // ── Étape 2 : Code OTP ───────────────────────────────────────────
            Text("Code OTP envoyé à votre contact.", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = otpCode,
                onValueChange = { otpCode = it },
                label = { Text("Code OTP (6 chiffres)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMessage = ""
                        val res = authService.validerOtp(email, otpCode)
                        isLoading = false
                        if (res.tokenJwt != null) {
                            tokenJwt = res.tokenJwt
                        } else {
                            errorMessage = res.message
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                Text(if (isLoading) "Vérification…" else "Valider le code OTP")
            }
        }

        if (errorMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
        }
    }
}
