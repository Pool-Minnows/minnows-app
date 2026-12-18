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
import com.poolminnows.app.api.ResetPasswordRequest
import com.poolminnows.app.api.ResultStatus
import com.poolminnows.app.api.Session
import com.poolminnows.app.api.SignupRequest
import com.poolminnows.app.api.Standing
import com.poolminnows.app.api.SubmitResultRequest
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

data class UiState(
    val session: Session? = null,
    val me: Standing? = null,
    val history: List<RatingPoint> = emptyList(),
    val sessions: List<PlaySession> = emptyList(),
    val awaitingMe: List<MatchResult> = emptyList(),
    val submittedByMe: List<MatchResult> = emptyList(),
    val leaderboard: List<Standing> = emptyList(),
    /** Where password reset codes go, if set. */
    val email: String? = null,
    /** An action (recording, confirming, saving) is in progress. */
    val loading: Boolean = false,
    /** A pull to refresh is in progress. */
    val refreshing: Boolean = false,
    /** Connected to the server's live updates, so the screens are current without refreshing. */
    val live: Boolean = false,
    /** Logging in or signing up is in progress. */
    val authBusy: Boolean = false,
    /** Why the last log-in or sign-up failed, shown on that screen. */
    val authError: String? = null,
    /** Good news on the sign-in screen, e.g. "we've sent a code". */
    val authNotice: String? = null,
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

    /** The app is on screen, so it should hold a live-updates connection. */
    private var visible = false
    private var liveJob: Job? = null

    init {
        // Still logged in from last time?
        store.load(serverUrl)?.let(::start)
    }

    fun logIn(username: String, password: String) =
        authenticate { it.login(LoginRequest(username.trim().lowercase(), password)) }

    fun signUp(username: String, password: String, displayName: String, email: String = "") =
        authenticate {
            it.signup(
                SignupRequest(username.trim().lowercase(), password, displayName.trim().ifEmpty { null }, email.trim().ifEmpty { null }),
            )
        }

    /** Emails a reset code; [onSent] moves the screen on to entering it. */
    fun requestReset(username: String, onSent: () -> Unit) = withAuth { auth ->
        val message = auth.requestReset(username.trim().lowercase())
        _state.update { it.copy(authBusy = false, authNotice = message) }
        onSent()
    }

    fun resetPassword(username: String, code: String, newPassword: String) =
        authenticate { it.resetPassword(ResetPasswordRequest(username.trim().lowercase(), code.trim(), newPassword)) }

    fun clearAuthMessages() = _state.update { it.copy(authError = null, authNotice = null) }

    private fun authenticate(call: suspend (MinnowsAuth) -> AuthResponse) = withAuth { auth ->
        val response = call(auth)
        val session = Session(serverUrl, response.playerId, response.displayName, response.token)
        store.save(session)
        start(session)
    }

    /** A call made before logging in, with the sign-in screen's busy and error state. */
    private fun withAuth(block: suspend (MinnowsAuth) -> Unit) {
        if (_state.value.authBusy) return
        _state.update { it.copy(authBusy = true, authError = null, authNotice = null) }
        viewModelScope.launch {
            val auth = MinnowsAuth(serverUrl, engine)
            try {
                block(auth)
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
        stopLive()
        api?.close()
        api = MinnowsApi(session, engine)
        _state.value = UiState(session = session)
        launchWithApi { api -> refreshNow(api) }
        if (visible) startLive()
    }

    /** The app came on screen: keep the screens current. */
    fun onScreen() {
        visible = true
        startLive()
    }

    /** The app went to the background: drop the connection rather than hold it open. */
    fun offScreen() {
        visible = false
        stopLive()
    }

    private fun startLive() {
        val api = api ?: return
        if (liveJob?.isActive == true) return
        liveJob = viewModelScope.launch { followLiveUpdates(api) }
    }

    private fun stopLive() {
        liveJob?.cancel()
        liveJob = null
        _state.update { it.copy(live = false) }
    }

    /** Re-fetches whatever the server says changed, reconnecting whenever the connection drops. */
    private suspend fun followLiveUpdates(api: MinnowsApi) {
        var retryDelay = LIVE_RETRY_MIN_MS
        while (currentCoroutineContext().isActive) {
            try {
                api.events { event ->
                    when (event) {
                        // Anything that changed while disconnected was missed: catch up.
                        "hello" -> {
                            retryDelay = LIVE_RETRY_MIN_MS
                            _state.update { it.copy(live = true) }
                            quietly { refreshNow(api) }
                        }
                        "results" -> quietly { refreshResults(api) }
                        "ratings" -> quietly { refreshRatings(api) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.status == 401) {
                    loginExpired()
                    return
                }
            } catch (_: Exception) {
                // Offline, or the server restarted: try again shortly.
            }
            _state.update { it.copy(live = false) }
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(LIVE_RETRY_MAX_MS)
        }
    }

    /** A background re-fetch: a failure isn't worth a message, the next update or refresh will catch up. */
    private suspend fun quietly(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (e.status == 401) loginExpired()
        } catch (_: Exception) {
        }
    }

    fun logOut() {
        stopLive()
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
        stopLive()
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

    fun updateEmail(email: String, currentPassword: String, onSaved: () -> Unit) = launchWithApi { api ->
        val profile = api.updateEmail(email.trim().ifEmpty { null }, currentPassword)
        onSaved()
        _state.update { it.copy(email = profile.email, message = if (profile.email == null) "Email removed" else "Email saved") }
    }

    fun changePassword(current: String, new: String, onChanged: () -> Unit) = launchWithApi { api ->
        api.changePassword(current, new)
        onChanged()
        _state.update { it.copy(message = "Password changed. Other devices were logged out.") }
    }

    /** Pull to refresh. */
    fun refresh() {
        val api = api ?: return
        if (_state.value.refreshing) return
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            try {
                refreshNow(api)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.status == 401) loginExpired() else _state.update { it.copy(message = e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(message = describe(e)) }
            } finally {
                _state.update { it.copy(refreshing = false) }
            }
        }
    }

    /**
     * Records one game. Every game is a single game on the client; the server
     * groups a run of games against the same opponent into a session. One game at
     * a time: the server refuses another while one between the two is unanswered.
     */
    @OptIn(ExperimentalTime::class)
    fun recordGame(opponentId: String, won: Boolean) = launchWithApi { api ->
        val opponent = opponentId.trim().lowercase()
        val result = try {
            api.submit(
                SubmitResultRequest(opponent, myGames = if (won) 1 else 0, opponentGames = if (won) 0 else 1, Clock.System.now().toString()),
            )
        } catch (e: ApiException) {
            // Refused because a game is already waiting: this phone hadn't heard yet, so catch up.
            if (e.status == 409) quietly { refreshResults(api) }
            throw e
        }
        // A matched report comes back as the opponent's original, so their name may be on either side.
        val opponentName = if (result.submittedBy == opponent) result.submittedByName else result.opponentName
        _state.update { state ->
            state.copy(
                // Shows "waiting" straight away, so a second swipe can't race the refresh.
                submittedByMe = if (result.status == ResultStatus.PENDING) state.submittedByMe + result else state.submittedByMe,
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

    // Ratings and sessions are recalculated in the background on the server. With live updates
    // the server says when they're ready; without, give it a moment and look.
    private suspend fun refreshAfterRecalculation(api: MinnowsApi) {
        if (_state.value.live) return
        delay(RECALCULATION_DELAY_MS)
        refreshRatings(api)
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
        val profile = async { api.profile() }
        _state.update {
            it.copy(
                me = standing.await(),
                history = history.await(),
                sessions = sessions.await(),
                awaitingMe = awaiting.await(),
                submittedByMe = submitted.await(),
                leaderboard = leaderboard.await(),
                email = profile.await().email,
            )
        }
    }

    /** After a "results" update: games reported against you, and answers to yours. */
    private suspend fun refreshResults(api: MinnowsApi) = coroutineScope {
        val awaiting = async { api.awaitingMe() }
        val submitted = async { api.submittedByMe() }
        _state.update { it.copy(awaitingMe = awaiting.await(), submittedByMe = submitted.await()) }
    }

    /** After a "ratings" update: the rankings, and your own rating, history and sessions. */
    private suspend fun refreshRatings(api: MinnowsApi) = coroutineScope {
        val me = _state.value.session?.playerId ?: return@coroutineScope
        val standing = async { api.standing(me) }
        val history = async { api.history(me) }
        val sessions = async { api.sessions(me) }
        val leaderboard = async { api.leaderboard() }
        _state.update {
            it.copy(me = standing.await(), history = history.await(), sessions = sessions.await(), leaderboard = leaderboard.await())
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
        const val LIVE_RETRY_MIN_MS = 1_000L
        const val LIVE_RETRY_MAX_MS = 30_000L

        fun describe(e: Exception): String =
            if (e is ApiException) e.message ?: "Something went wrong"
            // Anything else is a network failure.
            else "Can't reach the Minnows server. Check your internet connection and try again."
    }
}
