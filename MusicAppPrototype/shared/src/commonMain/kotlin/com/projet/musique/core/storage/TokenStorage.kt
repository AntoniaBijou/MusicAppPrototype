package com.projet.musique.core.storage

private const val KEY_JWT = "jwt_token"

class TokenStorage {
    private val storage = KeyValueStorage()

    fun saveToken(token: String) = storage.saveString(KEY_JWT, token)
    fun getToken(): String? = storage.getString(KEY_JWT)
    fun clearToken() = storage.remove(KEY_JWT)
}
