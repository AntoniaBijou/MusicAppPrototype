package com.projet.musique.features.auth

import com.projet.musique.core.storage.TokenStorage
import com.projet.musique.features.auth.model.AuthResponse
import kotlinx.coroutines.delay

class AuthService {

    private val tokenStorage = TokenStorage()

    fun getSavedToken(): String? = tokenStorage.getToken()

    fun deconnecter() = tokenStorage.clearToken()

    suspend fun connecter(email: String, mdp: String): AuthResponse {
        delay(1000)
        return if (email != "" && mdp != "") {
            AuthResponse(
                tokenJwt = null,
                necessiteOtp = true,
                message = "Code OTP envoyé avec succès"
            )
        } else {
            AuthResponse(
                tokenJwt = null,
                necessiteOtp = false,
                message = "Veuillez remplir tous les champs"
            )
        }
    }

    suspend fun validerOtp(email: String, code: String): AuthResponse {
        delay(1000)
        return if (code == "123456") {
            val generatedToken =
                "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkFudG9uaWEiLCJpYXQiOjE1MTYyMzkwMjJ9"
            tokenStorage.saveToken(generatedToken)
            AuthResponse(
                tokenJwt = generatedToken,
                necessiteOtp = false,
                message = "Connexion réussie !"
            )
        } else {
            AuthResponse(
                tokenJwt = null,
                necessiteOtp = false,
                message = "Code OTP incorrect (essayez 123456)"
            )
        }
    }
}
