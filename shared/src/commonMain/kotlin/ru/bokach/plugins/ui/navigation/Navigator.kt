package ru.bokach.plugins.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.bokach.plugins.Screen

class Navigator {

    private val _backStack = MutableStateFlow<List<Screen>>(listOf(Screen.Catalog))
    val backStack = _backStack.asStateFlow()

    /**
     * Opening one plugin from another replaces the top detail instead of
     * stacking details on top of each other: back from a plugin goes to the
     * list it was opened from.
     */
    fun open(screen: Screen) {
        _backStack.update { stack ->
            if (screen is Screen.PluginDetail && stack.lastOrNull() is Screen.PluginDetail) {
                stack.dropLast(1) + screen
            } else {
                stack + screen
            }
        }
    }

    fun back() {
        _backStack.update { stack -> if (stack.size > 1) stack.dropLast(1) else stack }
    }
}
