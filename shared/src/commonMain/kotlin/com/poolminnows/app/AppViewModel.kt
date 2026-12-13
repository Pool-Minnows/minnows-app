package com.poolminnows.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolminnows.app.api.MatchResult
import com.poolminnows.app.api.MinnowsApi
import com.poolminnows.app.api.RatingPoint
import com.poolminnows.app.api.Session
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

data class UiState(
    val session: Session? = null,
    val me: Standing? = null,
    val history: List<RatingPoint> = emptyList(),
    val awaitingMe: List<MatchResult> = emptyList(),
    val submittedByMe: List<MatchResult> = emptyList(),
    val leaderboard: List<Standing> = emptyList(),
    val loading: Boolean = false,
    /** A one-off message for a snackbar; cleared once shown. */
    val message: String? = null,
)

class AppViewModel(
    private val engine: HttpClientEngine? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var api: MinnowsApi? = null

    fun signIn(serverUrl: String, playerId: String, displayName: String) {
        val session = Session(serverUrl.trim(), playerId.trim(), displayName.trim().ifEmpty { playerId.trim() })
        api?.close()
        api = MinnowsApi(session, engine)
        _state.value = UiState(session = session)
        refresh()
    }

    fun signOut() {
        api?.close()
        api = null
        _state.value = UiState()
    }

    fun refresh() = launchWithApi { api -> refreshNow(api) }

    @OptIn(ExperimentalTime::class)
    fun submit(opponentId: String, myGames: Int, opponentGames: Int, onSent: () -> Unit = {}) = launchWithApi { api ->
        api.submit(SubmitResultRequest(opponentId.trim(), myGames, opponentGames, Clock.System.now().toString()))
        _state.update { it.copy(message = "Sent to ${opponentId.trim()} to confirm") }
        onSent()
        refreshNow(api)
    }

    fun confirm(result: MatchResult) = launchWithApi { api ->
        api.confirm(result.id)
        _state.update { it.copy(message = "Confirmed") }
        // Ratings are recalculated in the background on the server; give it a moment.
        refreshNow(api)
        delay(RECALCULATION_DELAY_MS)
        refreshNow(api)
    }

    fun dispute(result: MatchResult) = launchWithApi { api ->
        api.dispute(result.id)
        _state.update { it.copy(message = "Disputed. It won't count.") }
        refreshNow(api)
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    /** Loads everything the screens show, in parallel. */
    private suspend fun refreshNow(api: MinnowsApi) = coroutineScope {
        val me = _state.value.session?.playerId ?: return@coroutineScope
        val standing = async { api.standing(me) }
        val history = async { api.history(me) }
        val awaiting = async { api.awaitingMe() }
        val submitted = async { api.submittedByMe() }
        val leaderboard = async { api.leaderboard() }
        _state.update {
            it.copy(
                me = standing.await(),
                history = history.await(),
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
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "Something went wrong") }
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
    }
}
