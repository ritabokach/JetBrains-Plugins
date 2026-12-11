package ru.bokach.plugins.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

private val LocalLocaleTag = staticCompositionLocalOf<String?> { null }

actual object LocalAppLocale {
    private const val LANGUAGE_KEY = "AppleLanguages"
    private val default = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"

    actual val current: String
        @Composable get() = LocalLocaleTag.current ?: default

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        if (value == null) {
            NSUserDefaults.standardUserDefaults.removeObjectForKey(LANGUAGE_KEY)
        } else {
            NSUserDefaults.standardUserDefaults.setObject(arrayListOf(value), LANGUAGE_KEY)
        }
        return LocalLocaleTag.provides(value ?: default)
    }
}
