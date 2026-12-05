package ru.bokach.plugins

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.bokach.plugins.data.CatalogRepositoryImpl
import ru.bokach.plugins.data.cache.CatalogCache
import ru.bokach.plugins.data.remote.MarketplaceApi
import ru.bokach.plugins.data.remote.createHttpClient
import ru.bokach.plugins.data.settings.AppSettings
import ru.bokach.plugins.data.storage.rememberKeyValueStore
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.resources.Res
import ru.bokach.plugins.resources.action_toggle_language
import ru.bokach.plugins.resources.action_toggle_theme
import ru.bokach.plugins.resources.ic_theme
import ru.bokach.plugins.resources.language_short_en
import ru.bokach.plugins.resources.language_short_ru
import ru.bokach.plugins.ui.AppContent
import ru.bokach.plugins.ui.AppTheme
import ru.bokach.plugins.ui.components.AppScaffold
import ru.bokach.plugins.ui.locale.AppLocale
import ru.bokach.plugins.ui.locale.LocalAppLocale
import ru.bokach.plugins.ui.navigation.Navigator

@Composable
fun App() {
    val store = rememberKeyValueStore()
    val settings = remember(store) { AppSettings(store) }
    var darkTheme by remember { mutableStateOf(settings.darkTheme) }
    var language by remember { mutableStateOf(settings.language) }

    // The owner outlives a language switch, which recreates the keyed UI.
    val viewModelOwner = remember { AppViewModelStoreOwner() }
    DisposableEffect(viewModelOwner) { onDispose { viewModelOwner.viewModelStore.clear() } }

    // Client, repository and navigator are also outside AppLocale: changing
    // the language must not throw away the back stack or an open connection.
    val httpClient = remember { createHttpClient() }
    DisposableEffect(httpClient) { onDispose { httpClient.close() } }
    val repository: CatalogRepository = remember(httpClient, store) {
        CatalogRepositoryImpl(MarketplaceApi(httpClient), CatalogCache(store))
    }
    val navigator = remember { Navigator() }

    val backStack by navigator.backStack.collectAsStateWithLifecycle()
    val canGoBack by remember { derivedStateOf { backStack.size > 1 } }

    AppTheme(darkTheme) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelOwner) {
            AppLocale(language) {
                AppScaffold(
                    onBack = navigator::back.takeIf { canGoBack },
                    actions = {
                        IconButton(
                            onClick = {
                                val next = !darkTheme
                                darkTheme = next
                                settings.darkTheme = next
                            },
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_theme),
                                contentDescription = stringResource(Res.string.action_toggle_theme),
                            )
                        }
                        LanguageToggle(
                            onLanguageChange = { chosen ->
                                language = chosen
                                settings.language = chosen
                            },
                        )
                    },
                ) { modifier ->
                    AppContent(
                        navigator = navigator,
                        repository = repository,
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

/** Switches between Russian and English; the button shows the language it switches to. */
@Composable
private fun LanguageToggle(onLanguageChange: (String) -> Unit) {
    val current = LocalAppLocale.current
    val target = if (current.startsWith("ru")) "en" else "ru"
    val label = stringResource(
        if (target == "ru") Res.string.language_short_ru else Res.string.language_short_en,
    )
    val description = stringResource(Res.string.action_toggle_language)
    TextButton(
        onClick = { onLanguageChange(target) },
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** The ViewModel store owner sits outside AppLocale; the UI is recreated, the store is not. */
private class AppViewModelStoreOwner : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}
