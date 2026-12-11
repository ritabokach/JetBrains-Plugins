package ru.bokach.plugins.ui.locale

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

actual object LocalAppLocale {
    private var default: Locale? = null

    actual val current: String
        @Composable get() = LocalConfiguration.current.locales[0].toLanguageTag()

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val configuration = LocalConfiguration.current
        if (default == null) default = Locale.getDefault()
        val new = value?.let(Locale::forLanguageTag) ?: default!!
        Locale.setDefault(new)
        // Resources cache their strings per configuration, so the update has to
        // go through Resources as well as through the provided local.
        val updated = Configuration(configuration).apply { setLocale(new) }
        val resources = LocalContext.current.resources
        resources.updateConfiguration(updated, resources.displayMetrics)
        return LocalConfiguration.provides(updated)
    }
}
