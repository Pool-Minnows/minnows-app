package com.poolminnows.app

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings

@OptIn(ExperimentalSettingsImplementation::class)
actual fun platformSessionStore(): SessionStore = SettingsSessionStore(KeychainSettings(service = "com.poolminnows.app"))
