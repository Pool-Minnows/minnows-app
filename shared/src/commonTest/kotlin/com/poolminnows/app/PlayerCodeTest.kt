package com.poolminnows.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerCodeTest {
    @Test
    fun `round trips a player id`() {
        assertEquals("sam_99", PlayerCode.decode(PlayerCode.encode("sam_99")))
    }

    @Test
    fun `tolerates whitespace and a trailing slash`() {
        assertEquals("jo", PlayerCode.decode("  minnows://player/jo/ \n"))
    }

    @Test
    fun `rejects codes that are not Minnows player codes`() {
        assertNull(PlayerCode.decode("https://example.com"))
        assertNull(PlayerCode.decode("jo"))
        assertNull(PlayerCode.decode("minnows://player/"))
        assertNull(PlayerCode.decode("minnows://player/not valid!"))
    }
}
