package ru.bokach.plugins.ui.screens.detail

import ru.bokach.plugins.ui.model.PluginDetailUi

sealed interface PluginDetailState {
    data object Loading : PluginDetailState
    data object Error : PluginDetailState

    /** [isOffline] means the plugin is shown from the cache after a failed refresh. */
    data class Content(
        val plugin: PluginDetailUi,
        val isOffline: Boolean = false,
    ) : PluginDetailState
}
