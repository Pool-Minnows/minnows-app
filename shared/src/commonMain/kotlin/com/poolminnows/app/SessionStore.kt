package com.poolminnows.app

import com.poolminnows.app.api.Session
import com.russhwolf.settings.Settings

/** Remembers who is logged in, so the app opens straight to their screens. */
interface SessionStore {
    fun load(serverUrl: String): Session?
    fun save(session: Session)
    fun clear()
}

/** Where this platform keeps the login: the Keychain on iOS, app-private storage elsewhere. */
expect fun platformSessionStore(): SessionStore

class SettingsSessionStore(private val settings: Settings) : SessionStore {
    override fun load(serverUrl: String): Session? {
        val playerId = settings.getStringOrNull(PLAYER_ID_KEY) ?: return null
        val token = settings.getStringOrNull(TOKEN_KEY) ?: return null
        val name = settings.getStringOrNull(NAME_KEY) ?: playerId
        return Session(serverUrl, playerId, name, token)
    }

    override fun save(session: Session) {
        settings.putString(PLAYER_ID_KEY, session.playerId)
        settings.putString(NAME_KEY, session.displayName)
        settings.putString(TOKEN_KEY, session.token)
    }

    override fun clear() {
        listOf(PLAYER_ID_KEY, NAME_KEY, TOKEN_KEY).forEach(settings::remove)
    }

    private companion object {
        const val PLAYER_ID_KEY = "playerId"
        const val NAME_KEY = "displayName"
        const val TOKEN_KEY = "token"
    }
}

/** Forgets everything when the app closes. For tests. */
class InMemorySessionStore(private var session: Session? = null) : SessionStore {
    override fun load(serverUrl: String) = session
    override fun save(session: Session) { this.session = session }
    override fun clear() { session = null }
}
