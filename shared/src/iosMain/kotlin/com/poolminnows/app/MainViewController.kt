package com.poolminnows.app

import androidx.compose.ui.window.ComposeUIViewController

/** Called from Swift: the whole app as a UIViewController. */
@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController { App() }
