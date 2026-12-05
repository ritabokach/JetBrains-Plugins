package ru.bokach.plugins.data.storage

import androidx.compose.runtime.Composable

/**
 * The app's only persistence primitive: a key -> string store. There is no
 * database and no migration layer on purpose, so every platform can implement
 * it with something it already has.
 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

/** A store scoped to the composition's platform, created once per app. */
@Composable
expect fun rememberKeyValueStore(): KeyValueStore
