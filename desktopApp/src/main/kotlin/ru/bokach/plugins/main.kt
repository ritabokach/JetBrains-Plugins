package ru.bokach.plugins

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.compose.resources.stringResource
import ru.bokach.plugins.resources.Res
import ru.bokach.plugins.resources.app_title

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = stringResource(Res.string.app_title),
        // Wide by default: the two-pane layout should be visible at launch,
        // and narrowing the window is what switches to one pane.
        state = rememberWindowState(width = 1180.dp, height = 800.dp),
    ) {
        App()
    }
}
