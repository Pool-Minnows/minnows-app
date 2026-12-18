package com.poolminnows.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.poolminnows.app.PLAYER_ID
import com.poolminnows.app.UiState
import com.poolminnows.app.api.MatchResult
import com.poolminnows.app.api.PlaySession
import com.poolminnows.app.canScanQrCodes
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Every game is recorded on its own: swipe right for "I won", left for "I lost".
 * One game at a time: after a swipe, the card waits until the opponent confirms
 * (or swipes the same result themselves, which confirms it at once). The
 * scoreboard is tonight's confirmed score, from the server's current session.
 */
@Composable
fun PlayScreen(
    state: UiState,
    onGame: (opponent: String, won: Boolean) -> Unit,
    onConfirm: (List<MatchResult>) -> Unit,
    onDispute: (List<MatchResult>) -> Unit,
) {
    var opponent by rememberSaveable { mutableStateOf("") }
    var scanning by rememberSaveable { mutableStateOf(false) }
    val opponentId = opponent.trim().lowercase().takeIf { PLAYER_ID.matches(it) }

    if (scanning) {
        ScanCodeDialog(
            onScanned = { opponent = it; scanning = false },
            onDismiss = { scanning = false },
        )
    }

    // Where this pair stands: my game waiting on them, or theirs waiting on me (at most one, normally).
    val mine = opponentId?.let { id -> state.submittedByMe.firstOrNull { it.opponent == id } }
    val theirs = opponentId?.let { id -> state.awaitingMe.filter { it.submittedBy == id } }.orEmpty()
    // Reports from anyone else still get answered here, without leaving the table.
    val otherReports = state.awaitingMe.filter { it.submittedBy != opponentId }.groupBy { it.submittedBy }.values.toList()
    val canSwipe = opponentId != null && mine == null && theirs.isEmpty()

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (otherReports.isNotEmpty()) {
            Column(
                Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                otherReports.forEach { games -> ReportCard(games, onConfirm, onDispute) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                opponent, { opponent = it },
                label = { Text("Opponent's player id") },
                keyboardOptions = PlayerIdKeyboard,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            if (canScanQrCodes) {
                FilledTonalButton(onClick = { scanning = true }, modifier = Modifier.height(56.dp)) { Text("Scan") }
            }
        }

        if (opponentId != null) {
            val session = currentSession(state.sessions, opponentId)
            val name = session?.opponentName ?: mine?.opponentName ?: theirs.firstOrNull()?.submittedByName ?: opponentId
            Scoreboard(name, won = session?.myGames ?: 0, lost = session?.theirGames ?: 0)
        }

        // The card takes whatever room is left: a big target to swipe at the table.
        val cardModifier = Modifier.weight(1f).heightIn(min = 200.dp)
        when {
            theirs.isNotEmpty() -> Box(cardModifier, contentAlignment = Alignment.Center) { ReportCard(theirs, onConfirm, onDispute) }
            mine != null -> WaitingCard(mine, cardModifier)
            else -> SwipeResultCard(
                opponent = opponentId,
                onWon = { opponentId?.let { onGame(it, true) } },
                onLost = { opponentId?.let { onGame(it, false) } },
                modifier = cardModifier,
            )
        }

        // Tap fallback, for accessibility and for anyone who'd rather not swipe.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("or tap:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { opponentId?.let { onGame(it, false) } }, enabled = canSwipe) {
                Text("I lost", color = if (canSwipe) MinnowsColors.Loss else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { opponentId?.let { onGame(it, true) } }, enabled = canSwipe) {
                Text("I won", color = if (canSwipe) MinnowsColors.Win else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Shown after a swipe until the opponent answers; live updates swap it back to the swipe card. */
@Composable
private fun WaitingCard(game: MatchResult, modifier: Modifier) {
    val iWon = game.submitterGames > game.opponentGames
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator(Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.secondary)
        Text(
            "Waiting for ${game.opponentName}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            if (iWon) "You said you won" else "You said you lost",
            style = MaterialTheme.typography.titleMedium,
            color = if (iWon) MinnowsColors.Win else MinnowsColors.Loss,
        )
        Text(
            "Next game unlocks when they confirm. If they swipe the same result, it counts right away.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Tonight's confirmed score against this opponent, like the board on the wall. */
@Composable
private fun Scoreboard(opponentName: String, won: Int, lost: Int) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScoreSide("You", won, MinnowsColors.Win, Modifier.weight(1f))
        Text("–", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 20.dp))
        ScoreSide(opponentName, lost, MinnowsColors.Loss, Modifier.weight(1f))
    }
}

@Composable
private fun ScoreSide(name: String, score: Int, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            name.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("$score", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

/**
 * The session still going against [opponentId], if any: the server starts a new session
 * once a pair goes an hour without a game, so an older one is last time, not tonight.
 */
@OptIn(ExperimentalTime::class)
private fun currentSession(sessions: List<PlaySession>, opponentId: String): PlaySession? {
    val session = sessions.firstOrNull { it.opponentId == opponentId } ?: return null // newest first
    val ended = runCatching { Instant.parse(session.endedAt) }.getOrNull() ?: return null
    return session.takeIf { Clock.System.now() - ended <= SESSION_GAP }
}

private val SESSION_GAP = 60.minutes
