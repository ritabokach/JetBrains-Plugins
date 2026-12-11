package ru.bokach.plugins.data.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberKeyValueStore(): KeyValueStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        SharedPreferencesKeyValueStore(
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        )
    }
}

private const val PREFS_NAME = "ru.bokach.plugins.store"

/**
 * SharedPreferences is already a key -> string store backed by a file under
 * the app's data directory, so Android needs no storage code of its own.
 */
private class SharedPreferencesKeyValueStore(
    private val preferences: SharedPreferences,
) : KeyValueStore {

    override fun getString(key: String): String? =
        runCatching { preferences.getString(key, null) }.getOrNull()

    override fun putString(key: String, value: String) {
        runCatching { preferences.edit().putString(key, value).apply() }
    }

    override fun remove(key: String) {
        runCatching { preferences.edit().remove(key).apply() }
    }
}
