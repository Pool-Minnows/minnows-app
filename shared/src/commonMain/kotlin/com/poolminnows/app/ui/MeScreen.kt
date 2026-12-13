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
import androidx.compose.material3.MaterialTheme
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
import kotlin.math.roundToInt

@Composable
fun MeScreen(state: UiState) {
    val me = state.me
    val playerId = state.session?.playerId.orEmpty()
    val displayName = me?.displayName ?: playerId
    var showCode by rememberSaveable { mutableStateOf(false) }

    if (showCode) MyCodeDialog(playerId, displayName, onDismiss = { showCode = false })

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            // Rating card: a soft felt-to-cloth gradient gives the screen its one bit of colour.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh)),
                ).padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            me?.rating?.roundToInt()?.toString() ?: "—",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("${me?.gamesPlayed ?: 0} games rated", style = MaterialTheme.typography.bodyMedium)
                    }
                    FilledTonalButton(onClick = { showCode = true }) { Text("My code") }
                }
            }
        }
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
        if (state.sessions.isNotEmpty()) {
            item { SectionTitle("Recent sessions") }
            items(state.sessions.take(10), key = { "session-" + it.id }) { session ->
                StatRow(
                    "${session.startedAt.take(10)}  vs ${session.opponentName}",
                    "${session.myGames}–${session.theirGames}",
                    when (session.outcome) {
                        "WON" -> MinnowsColors.Win
                        "LOST" -> MinnowsColors.Loss
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
        item { SectionTitle("Rating history") }
        if (state.history.isEmpty()) {
            item { Text("No confirmed results yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(state.history.asReversed().take(20), key = { it.matchId }) { point ->
            val delta = (point.after - point.before).roundToInt()
            StatRow(
                point.playedAt.take(10),
                "${point.after.roundToInt()}  (${if (delta >= 0) "+" else ""}$delta)",
                if (delta >= 0) MinnowsColors.Win else MinnowsColors.Loss,
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
