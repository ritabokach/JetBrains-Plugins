package ru.bokach.plugins.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import ru.bokach.plugins.Screen
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.resources.Res
import ru.bokach.plugins.resources.detail_pane_empty
import ru.bokach.plugins.ui.navigation.AppNavDisplay
import ru.bokach.plugins.ui.navigation.CatalogDestination
import ru.bokach.plugins.ui.navigation.Navigator
import ru.bokach.plugins.ui.navigation.PluginDetailDestination
import ru.bokach.plugins.ui.navigation.VendorDestination

/** Below this width the app has one pane; above it, the list and the detail sit side by side. */
private val WIDE_BREAKPOINT = 840.dp

private val LIST_PANE_WIDTH = 380.dp

/**
 * The layout decides on available width alone, so a narrow desktop window
 * and a rotated tablet take the same branch.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppContent(
    navigator: Navigator,
    repository: CatalogRepository,
    modifier: Modifier = Modifier,
) {
    val backStack by navigator.backStack.collectAsStateWithLifecycle()
    BoxWithConstraints(modifier) {
        if (maxWidth >= WIDE_BREAKPOINT) {
            // The wide branch does not use NavDisplay, so the system back
            // gesture is wired to the back stack here. In the narrow branch
            // NavDisplay handles it; enabling both would handle it twice.
            BackHandler(enabled = backStack.size > 1) { navigator.back() }
            TwoPane(navigator, repository)
        } else {
            AppNavDisplay(navigator, repository, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun TwoPane(navigator: Navigator, repository: CatalogRepository) {
    Row(Modifier.fillMaxSize()) {
        CatalogDestination(
            navigator = navigator,
            repository = repository,
            modifier = Modifier.width(LIST_PANE_WIDTH).fillMaxHeight(),
        )
        VerticalDivider()
        Box(Modifier.weight(1f).fillMaxHeight()) {
            val backStack by navigator.backStack.collectAsStateWithLifecycle()
            when (val top = backStack.lastOrNull()) {
                null, is Screen.Catalog -> EmptyDetailPane()
                is Screen.PluginDetail -> PluginDetailDestination(
                    pluginId = top.pluginId,
                    navigator = navigator,
                    repository = repository,
                    modifier = Modifier.fillMaxSize(),
                )
                is Screen.VendorPage -> VendorDestination(
                    vendorSlug = top.vendorSlug,
                    navigator = navigator,
                    repository = repository,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun EmptyDetailPane() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.detail_pane_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
        )
    }
}
