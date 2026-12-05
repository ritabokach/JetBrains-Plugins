package ru.bokach.plugins.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.browser.window
import org.w3c.dom.events.Event

private val LocalLocaleTag = staticCompositionLocalOf<String?> { null }

actual object LocalAppLocale {
    actual val current: String
        @Composable get() = LocalLocaleTag.current ?: window.navigator.language

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        updateCustomLocale(value)
        return LocalLocaleTag.provides(value)
    }
}

/**
 * Compose resources on web read `navigator.languages`; index.html overrides
 * that property to return `window.__customLocale` when it is set.
 */
private fun updateCustomLocale(value: String?) {
    val custom = window.asDynamic()
    if (custom.__customLocale != value) {
        custom.__customLocale = value
        window.dispatchEvent(Event("languagechange"))
    }
}
