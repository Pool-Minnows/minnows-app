package com.poolminnows.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolminnows.app.api.ApiException
import com.poolminnows.app.api.AuthResponse
import com.poolminnows.app.api.LoginRequest
import com.poolminnows.app.api.MatchResult
import com.poolminnows.app.api.MinnowsAuth
import com.poolminnows.app.api.MinnowsApi
import com.poolminnows.app.api.PlaySession
import com.poolminnows.app.api.RatingPoint
import com.poolminnows.app.api.ResultStatus
import com.poolminnows.app.api.Session
import com.poolminnows.app.api.SignupRequest
import com.poolminnows.app.api.Standing
import com.poolminnows.app.api.SubmitResultRequest
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Games recorded against one opponent since they were picked: what you'd tell a friend about tonight. */
data class Tally(val opponentId: String, val opponentName: String = opponentId, val won: Int = 0, val lost: Int = 0)

data class UiState(
    val session: Session? = null,
    val me: Standing? = null,
    val history: List<RatingPoint> = emptyList(),
    val sessions: List<PlaySession> = emptyList(),
    val tally: Tally? = null,
    val awaitingMe: List<MatchResult> = emptyList(),
    val submittedByMe: List<MatchResult> = emptyList(),
    val leaderboard: List<Standing> = emptyList(),
    val loading: Boolean = false,
    /** Logging in or signing up is in progress. */
    val authBusy: Boolean = false,
    /** Why the last log-in or sign-up failed, shown on that screen. */
    val authError: String? = null,
    /** A one-off message for a snackbar; cleared once shown. */
    val message: String? = null,
)

class AppViewModel(
    private val engine: HttpClientEngine? = null,
    private val store: SessionStore = platformSessionStore(),
    private val serverUrl: String = SERVER_URL,
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var api: MinnowsApi? = null

    init {
        // Still logged in from last time?
        store.load(serverUrl)?.let(::start)
    }

    fun logIn(username: String, password: String) =
        authenticate { it.login(LoginRequest(username.trim().lowercase(), password)) }

    fun signUp(username: String, password: String, displayName: String) =
        authenticate { it.signup(SignupRequest(username.trim().lowercase(), password, displayName.trim().ifEmpty { null })) }

    private fun authenticate(call: suspend (MinnowsAuth) -> AuthResponse) {
        if (_state.value.authBusy) return
        _state.update { it.copy(authBusy = true, authError = null) }
        viewModelScope.launch {
            val auth = MinnowsAuth(serverUrl, engine)
            try {
                val response = call(auth)
                val session = Session(serverUrl, response.playerId, response.displayName, response.token)
                store.save(session)
                start(session)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(authBusy = false, authError = describe(e)) }
            } finally {
                auth.close()
            }
        }
    }

    private fun start(session: Session) {
        api?.close()
        api = MinnowsApi(session, engine)
        _state.value = UiState(session = session)
        refresh()
    }

    fun logOut() {
        val old = api
        if (old != null) {
            // Tell the server to forget this login; the app forgets it either way.
            viewModelScope.launch {
                runCatching { old.logout() }
                old.close()
            }
        }
        api = null
        store.clear()
        _state.value = UiState()
    }

    /** The server no longer accepts our login (expired, or the password was changed elsewhere). */
    private fun loginExpired() {
        api?.close()
        api = null
        store.clear()
        _state.value = UiState(authError = "You've been logged out. Please log in again.")
    }

    fun updateDisplayName(displayName: String) = launchWithApi { api ->
        val profile = api.updateDisplayName(displayName.trim())
        val session = _state.value.session?.copy(displayName = profile.displayName) ?: return@launchWithApi
        store.save(session)
        _state.update { it.copy(session = session, message = "Display name saved") }
        refreshNow(api)
    }

    fun changePassword(current: String, new: String, onChanged: () -> Unit) = launchWithApi { api ->
        api.changePassword(current, new)
        onChanged()
        _state.update { it.copy(message = "Password changed. Other devices were logged out.") }
    }

    fun refresh() = launchWithApi { api -> refreshNow(api) }

    /**
     * Records one game. Every game is a single game on the client; the server
     * groups a run of games against the same opponent into a session.
     */
    @OptIn(ExperimentalTime::class)
    fun recordGame(opponentId: String, won: Boolean) = launchWithApi { api ->
        val opponent = opponentId.trim().lowercase()
        val result = api.submit(
            SubmitResultRequest(opponent, myGames = if (won) 1 else 0, opponentGames = if (won) 0 else 1, Clock.System.now().toString()),
        )
        // A matched report comes back as the opponent's original, so their name may be on either side.
        val opponentName = if (result.submittedBy == opponent) result.submittedByName else result.opponentName
        _state.update { state ->
            val tally = (state.tally?.takeIf { it.opponentId == opponent } ?: Tally(opponent)).copy(opponentName = opponentName)
            state.copy(
                tally = if (won) tally.copy(won = tally.won + 1) else tally.copy(lost = tally.lost + 1),
                message = if (result.status == ResultStatus.CONFIRMED) {
                    "$opponentName reported it too. Confirmed."
                } else {
                    "Sent to $opponentName to confirm"
                },
            )
        }
        refreshNow(api)
        if (result.status == ResultStatus.CONFIRMED) refreshAfterRecalculation(api)
    }

    /** Confirms or disputes a whole batch, e.g. every game one opponent reported tonight. */
    fun confirmAll(results: List<MatchResult>) = launchWithApi { api ->
        api.confirmAll(results.map { it.id })
        _state.update { it.copy(message = if (results.size == 1) "Confirmed" else "Confirmed ${results.size} games") }
        refreshNow(api)
        refreshAfterRecalculation(api)
    }

    fun disputeAll(results: List<MatchResult>) = launchWithApi { api ->
        api.disputeAll(results.map { it.id })
        _state.update { it.copy(message = "Disputed. ${if (results.size == 1) "It" else "They"} won't count.") }
        refreshNow(api)
    }

    // Ratings and sessions are recalculated in the background on the server; give it a moment.
    private suspend fun refreshAfterRecalculation(api: MinnowsApi) {
        delay(RECALCULATION_DELAY_MS)
        refreshNow(api)
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    /** Loads everything the screens show, in parallel. */
    private suspend fun refreshNow(api: MinnowsApi) = coroutineScope {
        val me = _state.value.session?.playerId ?: return@coroutineScope
        val standing = async { api.standing(me) }
        val history = async { api.history(me) }
        val sessions = async { api.sessions(me) }
        val awaiting = async { api.awaitingMe() }
        val submitted = async { api.submittedByMe() }
        val leaderboard = async { api.leaderboard() }
        _state.update {
            it.copy(
                me = standing.await(),
                history = history.await(),
                sessions = sessions.await(),
                awaitingMe = awaiting.await(),
                submittedByMe = submitted.await(),
                leaderboard = leaderboard.await(),
            )
        }
    }

    /** Runs [block] with a loading indicator, turning any failure into a message. */
    private fun launchWithApi(block: suspend (MinnowsApi) -> Unit) {
        val api = api ?: return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            try {
                block(api)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.status == 401) loginExpired() else _state.update { it.copy(message = e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(message = describe(e)) }
            } finally {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    override fun onCleared() {
        api?.close()
    }

    private companion object {
        const val RECALCULATION_DELAY_MS = 750L

        fun describe(e: Exception): String =
            if (e is ApiException) e.message ?: "Something went wrong"
            // Anything else is a network failure. While the server is Tailscale-only, that's the usual cause.
            else "Can't reach the Minnows server. Check your connection and that Tailscale is on."
    }
}
