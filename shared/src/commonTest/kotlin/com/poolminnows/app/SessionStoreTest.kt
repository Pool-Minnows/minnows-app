package com.poolminnows.app

import com.poolminnows.app.api.Session
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionStoreTest {
    private val store = SettingsSessionStore(MapSettings())

    @Test
    fun `remembers the login until cleared`() {
        assertNull(store.load("https://server"))
        store.save(Session("https://server", "sam", "Sam", "tok"))
        assertEquals(Session("https://server", "sam", "Sam", "tok"), store.load("https://server"))
        store.clear()
        assertNull(store.load("https://server"))
    }
}
