package ru.bokach.plugins.data.storage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

@Composable
actual fun rememberKeyValueStore(): KeyValueStore = remember { WebKeyValueStore() }

/**
 * localStorage, shared by js and wasmJs. Access can throw when storage is
 * disabled or full, so every call is guarded.
 */
private class WebKeyValueStore : KeyValueStore {

    override fun getString(key: String): String? =
        runCatching { window.localStorage.getItem(key) }.getOrNull()

    override fun putString(key: String, value: String) {
        runCatching { window.localStorage.setItem(key, value) }
    }

    override fun remove(key: String) {
        runCatching { window.localStorage.removeItem(key) }
    }
}
