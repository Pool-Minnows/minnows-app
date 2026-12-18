package com.poolminnows.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.UiState
import com.poolminnows.app.api.MatchResult
import com.poolminnows.app.api.PlaySession
import com.poolminnows.app.api.RatingPoint
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onConfirm: (List<MatchResult>) -> Unit,
    onDispute: (List<MatchResult>) -> Unit,
) {
    val me = state.me
    val playerId = state.session?.playerId.orEmpty()
    val displayName = me?.displayName ?: playerId
    var showCode by rememberSaveable { mutableStateOf(false) }

    if (showCode) MyCodeDialog(playerId, displayName, onDismiss = { showCode = false })

    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Spacer(Modifier.height(4.dp)) }

            // Games an opponent reported that you didn't: only shown when there's something to answer.
            val reports = state.awaitingMe.groupBy { it.submittedBy }.values.toList()
            items(reports, key = { "report-" + it.first().submittedBy }) { games -> ReportCard(games, onConfirm, onDispute) }

            item { RatingCard(state, displayName, onShowCode = { showCode = true }) }

            me?.record?.let { record ->
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Record", style = MaterialTheme.typography.titleMedium)
                            StatRow("Sessions", "${record.sessionsWon}–${record.sessionsLost}" + if (record.sessionsTied > 0) "–${record.sessionsTied}" else "")
                            StatRow("Games", "${record.gamesWon}–${record.gamesLost}")
                        }
                    }
                }
            }
            if (state.submittedByMe.isNotEmpty()) {
                item { SectionTitle("Waiting for your opponent") }
                items(state.submittedByMe.groupBy { it.opponent }.values.toList(), key = { "pending-" + it.first().opponent }) { games ->
                    val won = games.sumOf { it.submitterGames }
                    val lost = games.sumOf { it.opponentGames }
                    StatRow(
                        "vs ${games.first().opponentName}",
                        "${games.size} game${if (games.size > 1) "s" else ""} · $won–$lost",
                        MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            item { SectionTitle("Sessions") }
            if (state.sessions.isEmpty()) {
                item { Text("No confirmed games yet. Record one from the Play tab.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(state.sessions, key = { "session-" + it.id }) { session -> SessionRow(session) }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun RatingCard(state: UiState, displayName: String, onShowCode: () -> Unit) {
    val me = state.me
    // Starting rating, then the rating after each game, oldest first.
    val ratings = state.history.firstOrNull()?.let { first -> listOf(first.before) + state.history.map { it.after } }.orEmpty()
    val monthChange = changeSince(state.history, days = 30)

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
            Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh)),
        ).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        me?.rating?.roundToInt()?.toString() ?: "—",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    monthChange?.let { change ->
                        Text(
                            "${signed(change)} this month",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (change >= 0) MinnowsColors.Win else MinnowsColors.Loss,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }
                Text("${me?.gamesPlayed ?: 0} games rated", style = MaterialTheme.typography.bodyMedium)
            }
            FilledTonalButton(onClick = onShowCode) { Text("My code") }
        }
        RatingChart(ratings, MinnowsColors.Felt, Modifier.fillMaxWidth().height(96.dp).padding(top = 12.dp))
    }
}

@Composable
private fun SessionRow(session: PlaySession) {
    val color = when (session.outcome) {
        "WON" -> MinnowsColors.Win
        "LOST" -> MinnowsColors.Loss
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("vs ${session.opponentName}", style = MaterialTheme.typography.titleMedium)
            Text(
                "${session.startedAt.take(10)} · ${session.games} game${if (session.games == 1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${session.myGames}–${session.theirGames}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            val change = session.ratingChange.roundToInt()
            Text(
                "${signed(change)} rating",
                style = MaterialTheme.typography.bodySmall,
                color = if (change >= 0) MinnowsColors.Win.copy(alpha = 0.8f) else MinnowsColors.Loss.copy(alpha = 0.8f),
            )
        }
    }
}

private fun signed(value: Int) = if (value >= 0) "+$value" else "$value"

/** Rating change over the last [days] days, or null if no games were rated in that time. */
@OptIn(ExperimentalTime::class)
private fun changeSince(history: List<RatingPoint>, days: Int): Int? {
    val since = Clock.System.now() - days.days
    val recent = history.filter { runCatching { Instant.parse(it.playedAt) >= since }.getOrDefault(false) }
    if (recent.isEmpty()) return null
    return (recent.last().after - recent.first().before).roundToInt()
}
