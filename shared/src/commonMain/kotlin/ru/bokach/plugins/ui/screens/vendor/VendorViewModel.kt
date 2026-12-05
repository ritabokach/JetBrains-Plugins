package ru.bokach.plugins.ui.screens.vendor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.bokach.plugins.Screen
import ru.bokach.plugins.domain.CatalogRepository
import ru.bokach.plugins.ui.model.toCards
import ru.bokach.plugins.ui.model.toUi
import ru.bokach.plugins.ui.navigation.Navigator
import ru.bokach.plugins.utils.suspendRunCatching

class VendorViewModel(
    private val vendorSlug: String,
    private val navigator: Navigator,
    private val repository: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<VendorState>(VendorState.Loading)
    val state: StateFlow<VendorState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onIntent(intent: VendorIntent) {
        when (intent) {
            is VendorIntent.PluginClicked ->
                navigator.open(Screen.PluginDetail(intent.pluginId))
            VendorIntent.Retry -> load()
        }
    }

    /**
     * Vendor and its plugins are cached together: the plugin search needs the
     * public name, which only the vendor record carries. Cache is shown first,
     * the network refreshes it, a failure leaves the cache marked offline.
     */
    private fun load() {
        loadJob?.cancel()
        val visible = _state.value as? VendorState.Content
        loadJob = viewModelScope.launch {
            val cachedContent = if (visible == null) cachedContent() else null
            if (cachedContent != null) {
                _state.value = cachedContent
            } else if (visible == null) {
                _state.value = VendorState.Loading
            }
            suspendRunCatching {
                val vendor = repository.getVendor(vendorSlug)
                val plugins = repository.getPluginsByVendor(vendor.name)
                VendorState.Content(
                    vendor = vendor.toUi(),
                    plugins = plugins.items.toCards(),
                    totalPlugins = plugins.total,
                )
            }.fold(
                onSuccess = { _state.value = it },
                onFailure = {
                    val fallback = cachedContent ?: visible
                    _state.value = fallback?.copy(isOffline = true) ?: VendorState.Error
                },
            )
        }
    }

    private suspend fun cachedContent(): VendorState.Content? {
        val vendor = suspendRunCatching { repository.cachedVendor(vendorSlug) }.getOrNull() ?: return null
        val plugins = suspendRunCatching {
            repository.cachedPluginsByVendor(vendor.name, 0)
        }.getOrNull() ?: return null
        return VendorState.Content(
            vendor = vendor.toUi(),
            plugins = plugins.items.toCards(),
            totalPlugins = plugins.total,
        )
    }
}
