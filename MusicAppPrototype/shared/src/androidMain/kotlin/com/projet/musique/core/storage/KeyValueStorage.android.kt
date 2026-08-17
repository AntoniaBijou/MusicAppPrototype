package com.projet.musique.core.storage

import android.content.Context
import android.content.SharedPreferences
import com.projet.musique.core.AndroidContextProvider

actual class KeyValueStorage {
    private val prefs: SharedPreferences =
        AndroidContextProvider.context.getSharedPreferences("app_session", Context.MODE_PRIVATE)

    actual fun saveString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    actual fun getString(key: String): String? = prefs.getString(key, null)

    actual fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}
