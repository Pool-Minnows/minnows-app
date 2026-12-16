package com.poolminnows.app.api

import kotlinx.serialization.Serializable

// Mirrors minnows-api's JSON. Hand-written for now; later these can be
// generated from an OpenAPI spec published by the API.

@Serializable
enum class ResultStatus { PENDING, CONFIRMED, DISPUTED }

@Serializable
data class SubmitResultRequest(
    val opponentId: String,
    val myGames: Int,
    val opponentGames: Int,
    val playedAt: String,
)

@Serializable
data class MatchResult(
    val id: String,
    val submittedBy: String,
    val submittedByName: String,
    val opponent: String,
    val opponentName: String,
    val submitterGames: Int,
    val opponentGames: Int,
    val playedAt: String,
    val status: ResultStatus,
)

@Serializable
data class Record(
    val sessionsWon: Int,
    val sessionsLost: Int,
    val sessionsTied: Int,
    val gamesWon: Int,
    val gamesLost: Int,
)

/** A run of games against one opponent, grouped by the server; from my side. */
@Serializable
data class PlaySession(
    val id: String,
    val opponentId: String,
    val opponentName: String,
    val myGames: Int,
    val theirGames: Int,
    /** WON, LOST or TIED. */
    val outcome: String,
    val startedAt: String,
    val endedAt: String,
    val games: Int,
    /** How much my rating moved over the session's games. */
    val ratingChange: Double = 0.0,
)

@Serializable
data class ResolveResultsRequest(val resultIds: List<String>)

@Serializable
data class Standing(
    val playerId: String,
    val displayName: String,
    val rating: Double,
    val gamesPlayed: Int,
    val record: Record,
)

@Serializable
data class RatingPoint(
    val matchId: String,
    val playedAt: String,
    val before: Double,
    val after: Double,
)

@Serializable
data class ErrorResponse(val error: String)

@Serializable
data class SignupRequest(val username: String, val password: String, val displayName: String? = null, val email: String? = null)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class AuthResponse(val token: String, val playerId: String, val displayName: String)

@Serializable
data class Profile(val playerId: String, val displayName: String, val email: String? = null)

@Serializable
data class UpdateProfileRequest(val displayName: String)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
data class UpdateEmailRequest(val email: String?, val currentPassword: String)

@Serializable
data class ResetRequest(val username: String)

@Serializable
data class ResetRequestedResponse(val message: String)

@Serializable
data class ResetPasswordRequest(val username: String, val code: String, val newPassword: String)
