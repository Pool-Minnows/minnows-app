package com.poolminnows.app.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** A logged-in player. [token] is sent with every request; the server issued it at login. */
data class Session(
    val serverUrl: String,
    val playerId: String,
    val displayName: String,
    val token: String,
) {
    override fun toString() = "Session($serverUrl, $playerId, $displayName)" // keeps the token out of logs
}

/** An error the API returned, with its message, e.g. "Unknown opponent". */
class ApiException(val status: Int, message: String) : Exception(message)

class MinnowsApi(session: Session, engine: HttpClientEngine? = null) {

    private val json = Json { ignoreUnknownKeys = true }

    private val client = (if (engine != null) HttpClient(engine) { configure(session) } else HttpClient { configure(session) })

    private fun io.ktor.client.HttpClientConfig<*>.configure(session: Session) {
        install(ContentNegotiation) { json(json) }
        defaultRequest {
            url(session.serverUrl.trimEnd('/') + "/")
            bearerAuth(session.token)
        }
    }

    suspend fun standing(playerId: String): Standing = client.get("players/$playerId").orThrow().body()

    suspend fun history(playerId: String): List<RatingPoint> = client.get("players/$playerId/history").orThrow().body()

    suspend fun sessions(playerId: String): List<PlaySession> = client.get("players/$playerId/sessions").orThrow().body()

    suspend fun leaderboard(limit: Int = 50): List<Standing> = client.get("leaderboard?limit=$limit").orThrow().body()

    suspend fun awaitingMe(): List<MatchResult> = client.get("results/awaiting-me").orThrow().body()

    suspend fun submittedByMe(): List<MatchResult> = client.get("results/submitted").orThrow().body()

    /**
     * Records a result. If the opponent already reported the same game, the server
     * confirms it on the spot and the returned result is CONFIRMED.
     */
    suspend fun submit(request: SubmitResultRequest): MatchResult =
        client.post("results") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.orThrow().body()

    suspend fun confirmAll(resultIds: List<String>): List<MatchResult> = resolve("results/confirm", resultIds)

    suspend fun disputeAll(resultIds: List<String>): List<MatchResult> = resolve("results/dispute", resultIds)

    private suspend fun resolve(path: String, resultIds: List<String>): List<MatchResult> =
        client.post(path) {
            contentType(ContentType.Application.Json)
            setBody(ResolveResultsRequest(resultIds))
        }.orThrow().body()

    suspend fun profile(): Profile = client.get("me").orThrow().body()

    suspend fun updateDisplayName(displayName: String): Profile =
        client.put("me") {
            contentType(ContentType.Application.Json)
            setBody(UpdateProfileRequest(displayName))
        }.orThrow().body()

    /** Sets the address reset codes go to; null or blank removes it. */
    suspend fun updateEmail(email: String?, currentPassword: String): Profile =
        client.put("me/email") {
            contentType(ContentType.Application.Json)
            setBody(UpdateEmailRequest(email, currentPassword))
        }.orThrow().body()

    /** Also logs out every other device. */
    suspend fun changePassword(current: String, new: String) {
        client.post("me/password") {
            contentType(ContentType.Application.Json)
            setBody(ChangePasswordRequest(current, new))
        }.orThrow()
    }

    suspend fun logout() {
        client.post("auth/logout").orThrow()
    }

    fun close() = client.close()
}

/** Signing up and logging in: the calls made before there is a [Session]. */
class MinnowsAuth(serverUrl: String, engine: HttpClientEngine? = null) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = (if (engine != null) HttpClient(engine) { configure(serverUrl) } else HttpClient { configure(serverUrl) })

    private fun io.ktor.client.HttpClientConfig<*>.configure(serverUrl: String) {
        install(ContentNegotiation) { json(json) }
        defaultRequest { url(serverUrl.trimEnd('/') + "/") }
    }

    suspend fun signup(request: SignupRequest): AuthResponse =
        client.post("auth/signup") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.orThrow().body()

    suspend fun login(request: LoginRequest): AuthResponse =
        client.post("auth/login") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.orThrow().body()

    /** Asks for a reset code by email. Returns the server's message; it doesn't say whether the account exists. */
    suspend fun requestReset(username: String): String =
        client.post("auth/reset") {
            contentType(ContentType.Application.Json)
            setBody(ResetRequest(username))
        }.orThrow().body<ResetRequestedResponse>().message

    /** Sets a new password with the emailed code; logs out every device and logs this one in. */
    suspend fun resetPassword(request: ResetPasswordRequest): AuthResponse =
        client.post("auth/reset/confirm") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.orThrow().body()

    fun close() = client.close()
}

private suspend fun HttpResponse.orThrow(): HttpResponse {
    if (status.isSuccess()) return this
    val message = runCatching { body<ErrorResponse>().error }.getOrElse { "Request failed (${status.value})" }
    throw ApiException(status.value, message)
}
