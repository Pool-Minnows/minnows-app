package com.poolminnows.app

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.poolminnows.app.ui.MinnowsAppIcon

/**
 * Desktop window sized like a phone, for quick local development against the API.
 * Set MINNOWS_PLAYER (and optionally MINNOWS_NAME, MINNOWS_SERVER) to skip the sign-in screen.
 */
fun main() = application {
    val viewModel = remember {
        AppViewModel().apply {
            System.getenv("MINNOWS_PLAYER")?.let { player ->
                signIn(
                    serverUrl = System.getenv("MINNOWS_SERVER") ?: defaultServerUrl,
                    playerId = player,
                    displayName = System.getenv("MINNOWS_NAME") ?: player,
                )
            }
        }
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Minnows",
        icon = rememberVectorPainter(MinnowsAppIcon),
        state = rememberWindowState(width = 420.dp, height = 820.dp),
    ) {
        App(viewModel)
    }
}
