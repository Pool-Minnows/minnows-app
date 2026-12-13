package com.poolminnows.app

/** What the API accepts as a player id. */
val PLAYER_ID = Regex("[A-Za-z0-9_-]{1,64}")

/**
 * The contents of a player's QR code. A URI, so a future deep link can open
 * the app straight to "record a game against this player".
 */
object PlayerCode {
    private const val PREFIX = "minnows://player/"

    fun encode(playerId: String): String = PREFIX + playerId

    /** The player id in a scanned code, or null if it isn't a Minnows player code. */
    fun decode(scanned: String): String? {
        val text = scanned.trim()
        if (!text.startsWith(PREFIX)) return null
        return text.removePrefix(PREFIX).trimEnd('/').takeIf { PLAYER_ID.matches(it) }
    }
}
