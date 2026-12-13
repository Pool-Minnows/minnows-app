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
    val opponent: String,
    val submitterGames: Int,
    val opponentGames: Int,
    val playedAt: String,
    val status: ResultStatus,
)

@Serializable
data class Record(
    val singleGamesWon: Int,
    val singleGamesLost: Int,
    val matchesWon: Int,
    val matchesLost: Int,
    val gamesWon: Int,
    val gamesLost: Int,
)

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
