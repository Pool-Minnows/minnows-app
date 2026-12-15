package com.poolminnows.app

import com.russhwolf.settings.Settings

// The app's private SharedPreferences, which other apps can't read.
actual fun platformSessionStore(): SessionStore = SettingsSessionStore(Settings())
