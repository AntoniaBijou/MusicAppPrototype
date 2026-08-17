package com.projet.musique.core.storage

expect class KeyValueStorage() {
    fun saveString(key: String, value: String)
    fun getString(key: String): String?
    fun remove(key: String)
}
