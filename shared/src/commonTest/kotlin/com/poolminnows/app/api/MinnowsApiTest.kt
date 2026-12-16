package com.poolminnows.app.api

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MinnowsApiTest {

    private val session = Session("http://api.test/", playerId = "sam", displayName = "Sam", token = "tok123")
    private val requests = mutableListOf<HttpRequestData>()

    private fun engine(status: HttpStatusCode, body: String) = MockEngine { request ->
        requests += request
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
    }

    private fun api(status: HttpStatusCode = HttpStatusCode.OK, body: String) = MinnowsApi(session, engine(status, body))

    private fun auth(status: HttpStatusCode = HttpStatusCode.OK, body: String) = MinnowsAuth("http://api.test/", engine(status, body))

    @Test
    fun `sends the login token and parses standings`() = runTest {
        val standing = api(
            body = """{"playerId":"sam","displayName":"Sam","rating":1216.0,"gamesPlayed":12,
                "record":{"sessionsWon":1,"sessionsLost":0,"sessionsTied":0,"gamesWon":7,"gamesLost":5}}""",
        ).standing("sam")

        assertEquals(1216.0, standing.rating)
        assertEquals(1, standing.record.sessionsWon)
        val request = requests.single()
        assertEquals("http://api.test/players/sam", request.url.toString())
        assertEquals("Bearer tok123", request.headers[HttpHeaders.Authorization])
        assertEquals(null, request.headers["X-Player-Id"])
    }

    @Test
    fun `submits results as json`() = runTest {
        api(
            status = HttpStatusCode.Created,
            body = """{"id":"r1","submittedBy":"sam","submittedByName":"Sam","opponent":"alex","opponentName":"Alex","submitterGames":7,"opponentGames":5,
                "playedAt":"2026-12-12T20:00:00Z","status":"PENDING"}""",
        ).submit(SubmitResultRequest("alex", 7, 5, "2026-12-12T20:00:00Z"))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/results", request.url.encodedPath)
        val sent = (request.body as TextContent).text
        assertTrue(sent.contains("\"opponentId\":\"alex\""), sent)
        assertTrue(sent.contains("\"myGames\":7"), sent)
    }

    @Test
    fun `confirms a batch of results in one request`() = runTest {
        api(body = "[]").confirmAll(listOf("r1", "r2"))

        val request = requests.single()
        assertEquals("/results/confirm", request.url.encodedPath)
        assertEquals("""{"resultIds":["r1","r2"]}""", (request.body as TextContent).text)
    }

    @Test
    fun `api errors surface the server's message`() = runTest {
        val error = assertFailsWith<ApiException> {
            api(HttpStatusCode.NotFound, """{"error":"Unknown opponent"}""").confirmAll(listOf("nope"))
        }
        assertEquals(404, error.status)
        assertEquals("Unknown opponent", error.message)
    }

    @Test
    fun `logs in without a token and returns the new one`() = runTest {
        val response = auth(body = """{"token":"t1","playerId":"sam","displayName":"Sam"}""").login(LoginRequest("sam", "secret pw"))

        assertEquals(AuthResponse("t1", "sam", "Sam"), response)
        val request = requests.single()
        assertEquals("/auth/login", request.url.encodedPath)
        assertEquals(null, request.headers[HttpHeaders.Authorization])
        assertEquals("""{"username":"sam","password":"secret pw"}""", (request.body as TextContent).text)
    }

    @Test
    fun `sign-up errors carry the server's message`() = runTest {
        val error = assertFailsWith<ApiException> {
            auth(HttpStatusCode.Conflict, """{"error":"That username is taken"}""").signup(SignupRequest("sam", "secret pw"))
        }
        assertEquals(409, error.status)
        assertEquals("That username is taken", error.message)
    }

    @Test
    fun `updates the display name`() = runTest {
        val profile = api(body = """{"playerId":"sam","displayName":"Slick Sam"}""").updateDisplayName("Slick Sam")

        assertEquals("Slick Sam", profile.displayName)
        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/me", request.url.encodedPath)
        assertEquals("""{"displayName":"Slick Sam"}""", (request.body as TextContent).text)
    }

    @Test
    fun `requests a reset code and sets a new password with it`() = runTest {
        val message = auth(HttpStatusCode.Accepted, """{"message":"Code sent"}""").requestReset("sam")
        assertEquals("Code sent", message)
        assertEquals("/auth/reset", requests.last().url.encodedPath)
        assertEquals("""{"username":"sam"}""", (requests.last().body as TextContent).text)

        val response = auth(body = """{"token":"t2","playerId":"sam","displayName":"Sam"}""")
            .resetPassword(ResetPasswordRequest("sam", "123456", "new password"))
        assertEquals("t2", response.token)
        val request = requests.last()
        assertEquals("/auth/reset/confirm", request.url.encodedPath)
        assertEquals(null, request.headers[HttpHeaders.Authorization])
        assertEquals("""{"username":"sam","code":"123456","newPassword":"new password"}""", (request.body as TextContent).text)
    }

    @Test
    fun `updates the email with the password`() = runTest {
        val profile = api(body = """{"playerId":"sam","displayName":"Sam","email":"sam@example.com"}""")
            .updateEmail("sam@example.com", "secret pw")

        assertEquals("sam@example.com", profile.email)
        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/me/email", request.url.encodedPath)
        assertEquals("""{"email":"sam@example.com","currentPassword":"secret pw"}""", (request.body as TextContent).text)
    }

    @Test
    fun `the token is kept out of logs`() {
        assertTrue("tok123" !in session.toString())
    }
}
