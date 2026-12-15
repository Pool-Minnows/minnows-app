package com.poolminnows.app

import com.russhwolf.settings.Settings

// java.util.prefs for the current OS user.
actual fun platformSessionStore(): SessionStore = SettingsSessionStore(Settings())
