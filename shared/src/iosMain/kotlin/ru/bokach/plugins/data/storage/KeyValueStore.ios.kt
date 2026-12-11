package ru.bokach.plugins.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
actual fun rememberKeyValueStore(): KeyValueStore =
    remember { UserDefaultsKeyValueStore() }

/** NSUserDefaults is a string-keyed plist next to the app bundle. */
private class UserDefaultsKeyValueStore : KeyValueStore {

    private val defaults = NSUserDefaults.standardUserDefaults

    override fun getString(key: String): String? =
        runCatching { defaults.stringForKey(key) }.getOrNull()

    override fun putString(key: String, value: String) {
        runCatching { defaults.setObject(value, forKey = key) }
    }

    override fun remove(key: String) {
        runCatching { defaults.removeObjectForKey(key) }
    }
}
