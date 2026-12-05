package ru.bokach.plugins.data.settings

import ru.bokach.plugins.data.storage.KeyValueStore

/**
 * The two settings the app keeps between launches. Reads fall back to
 * defaults and writes are best effort: a broken store must not crash the app.
 */
class AppSettings(private val store: KeyValueStore) {

    var darkTheme: Boolean
        get() = runCatching { store.getString(KEY_DARK_THEME)?.toBooleanStrictOrNull() }
            .getOrNull() ?: false
        set(value) {
            runCatching { store.putString(KEY_DARK_THEME, value.toString()) }
        }

    /** A BCP-47 language tag, or null when the system locale decides. */
    var language: String?
        get() = runCatching { store.getString(KEY_LANGUAGE)?.takeIf { it.isNotBlank() } }.getOrNull()
        set(value) {
            runCatching {
                if (value == null) store.remove(KEY_LANGUAGE) else store.putString(KEY_LANGUAGE, value)
            }
        }

    private companion object {
        const val KEY_DARK_THEME = "settings:dark-theme"
        const val KEY_LANGUAGE = "settings:language"
    }
}
