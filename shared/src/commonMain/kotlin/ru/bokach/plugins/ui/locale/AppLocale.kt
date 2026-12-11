package ru.bokach.plugins.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.key

/**
 * The app language as Compose resources see it. Each platform reads and
 * changes its own locale source: JVM/Android locale, iOS preferred languages,
 * or the `navigator.languages` override on web.
 */
expect object LocalAppLocale {
    val current: String @Composable get
    @Composable infix fun provides(value: String?): ProvidedValue<*>
}

/**
 * Puts the chosen locale around the UI and keys the content by it, so every
 * label is read again when the language changes. Pass null for the system
 * locale.
 */
@Composable
fun AppLocale(locale: String?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppLocale provides locale) {
        key(locale) { content() }
    }
}
