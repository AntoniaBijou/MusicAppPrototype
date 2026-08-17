package com.projet.musique.core.storage

import java.util.prefs.Preferences

actual class KeyValueStorage {
    private val prefs: Preferences =
        Preferences.userRoot().node("com/projet/musique/app_session")

    actual fun saveString(key: String, value: String) {
        prefs.put(key, value)
    }

    actual fun getString(key: String): String? = prefs.get(key, null)

    actual fun remove(key: String) {
        prefs.remove(key)
    }
}
