package ru.bokach.plugins.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.ui.screens.catalog.CatalogScreen
import ru.bokach.plugins.ui.screens.catalog.CatalogViewModel
import ru.bokach.plugins.ui.screens.detail.PluginDetailScreen
import ru.bokach.plugins.ui.screens.detail.PluginDetailViewModel
import ru.bokach.plugins.ui.screens.vendor.VendorScreen
import ru.bokach.plugins.ui.screens.vendor.VendorViewModel

/**
 * One destination per screen, wiring a ViewModel to its composable. Both the
 * NavDisplay entries and the wide two-pane layout use these, so neither
 * repeats the ViewModel setup.
 */
@Composable
fun CatalogDestination(
    navigator: Navigator,
    repository: CatalogRepository,
    modifier: Modifier = Modifier,
) {
    val viewModel: CatalogViewModel = viewModel(key = "catalog") {
        CatalogViewModel(navigator, repository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CatalogScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}

@Composable
fun PluginDetailDestination(
    pluginId: Int,
    navigator: Navigator,
    repository: CatalogRepository,
    modifier: Modifier = Modifier,
) {
    val viewModel: PluginDetailViewModel = viewModel(key = "plugin-$pluginId") {
        PluginDetailViewModel(pluginId, navigator, repository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    PluginDetailScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}

@Composable
fun VendorDestination(
    vendorSlug: String,
    navigator: Navigator,
    repository: CatalogRepository,
    modifier: Modifier = Modifier,
) {
    val viewModel: VendorViewModel = viewModel(key = "vendor-$vendorSlug") {
        VendorViewModel(vendorSlug, navigator, repository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    VendorScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
