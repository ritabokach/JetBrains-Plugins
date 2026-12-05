package ru.bokach.plugins.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.bokach.plugins.Screen
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.ui.model.PluginDetailUi
import ru.bokach.plugins.ui.model.toDetail
import ru.bokach.plugins.ui.navigation.Navigator
import ru.bokach.plugins.utils.suspendRunCatching

class PluginDetailViewModel(
    private val pluginId: Int,
    private val navigator: Navigator,
    private val repository: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<PluginDetailState>(PluginDetailState.Loading)
    val state: StateFlow<PluginDetailState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onIntent(intent: PluginDetailIntent) {
        when (intent) {
            PluginDetailIntent.VendorClicked -> {
                val content = _state.value as? PluginDetailState.Content ?: return
                val vendorSlug = content.plugin.vendorSlug ?: return
                navigator.open(Screen.VendorPage(vendorSlug))
            }
            PluginDetailIntent.Retry -> load()
        }
    }

    /**
     * A cached copy is shown at once, then refreshed. On failure the cached
     * copy stays and is marked offline; with no cache at all the screen shows
     * the error state.
     */
    private fun load() {
        loadJob?.cancel()
        val visible = _state.value as? PluginDetailState.Content
        loadJob = viewModelScope.launch {
            val cached = if (visible == null) {
                suspendRunCatching { repository.cachedPlugin(pluginId) }.getOrNull()
            } else {
                null
            }
            if (cached != null) {
                _state.value = PluginDetailState.Content(cached.toDetail())
            } else if (visible == null) {
                _state.value = PluginDetailState.Loading
            }
            suspendRunCatching { repository.getPlugin(pluginId).toDetail() }
                .onSuccess { _state.value = PluginDetailState.Content(it) }
                .onFailure {
                    val fallback: PluginDetailUi? = cached?.toDetail() ?: visible?.plugin
                    _state.value = if (fallback != null) {
                        PluginDetailState.Content(fallback, isOffline = true)
                    } else {
                        PluginDetailState.Error
                    }
                }
        }
    }
}
