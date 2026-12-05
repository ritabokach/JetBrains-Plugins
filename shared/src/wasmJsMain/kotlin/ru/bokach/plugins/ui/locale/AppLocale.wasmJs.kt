package ru.bokach.plugins.ui.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.JsFun
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.window

private val LocalLocaleTag = staticCompositionLocalOf<String?> { null }

actual object LocalAppLocale {
    actual val current: String
        @Composable get() = LocalLocaleTag.current ?: window.navigator.language

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        setCustomLocale(value.orEmpty())
        return LocalLocaleTag.provides(value)
    }
}

/**
 * wasmJs has neither `js()` nor `asDynamic()`, so the same
 * `window.__customLocale` assignment is written as a JavaScript function.
 * An empty string means "system locale" and stays falsy in index.html.
 */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(value) => { window.__customLocale = value || null; window.dispatchEvent(new Event('languagechange')); }")
private external fun setCustomLocale(value: String)
