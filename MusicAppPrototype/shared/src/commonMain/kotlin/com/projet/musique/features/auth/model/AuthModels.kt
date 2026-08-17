package com.projet.musique.features.auth.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val email: String,
    val motDePasse: String
)

@Serializable
data class OtpVerifyRequest(
    val email: String,
    val codeOtp: String
)

@Serializable
data class AuthResponse(
    val tokenJwt: String? = null,
    val necessiteOtp: Boolean = false,
    val message: String
)
