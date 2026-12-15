package com.poolminnows.app

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.poolminnows.app.ui.MinnowsAppIcon

/**
 * Desktop window sized like a phone, for quick local development.
 * MINNOWS_SERVER points it at another API, e.g. http://localhost:8080 for `./gradlew runDev`.
 */
fun main() = application {
    val viewModel = remember { AppViewModel(serverUrl = System.getenv("MINNOWS_SERVER") ?: SERVER_URL) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Minnows",
        icon = rememberVectorPainter(MinnowsAppIcon),
        state = rememberWindowState(width = 420.dp, height = 820.dp),
    ) {
        App(viewModel)
    }
}
