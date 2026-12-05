package ru.bokach.plugins.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

private val LocalLocaleTag = staticCompositionLocalOf<String?> { null }

actual object LocalAppLocale {
    private var default: Locale? = null

    actual val current: String
        @Composable get() = LocalLocaleTag.current ?: Locale.getDefault().toLanguageTag()

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        if (default == null) default = Locale.getDefault()
        val new = value?.let(Locale::forLanguageTag) ?: default!!
        Locale.setDefault(new)
        return LocalLocaleTag.provides(new.toLanguageTag())
    }
}
