package com.poolminnows.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.UiState
import com.poolminnows.app.api.MatchResult

/**
 * Pending games are grouped by who reported them, so a night of games is one
 * card with one Confirm, not a stack of separate ones.
 */
@Composable
fun ConfirmScreen(state: UiState, onConfirm: (List<MatchResult>) -> Unit, onDispute: (List<MatchResult>) -> Unit) {
    if (state.awaitingMe.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
            Text("Nothing to confirm.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val byReporter = state.awaitingMe.groupBy { it.submittedBy }.values.toList()

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(byReporter, key = { it.first().submittedBy }) { games ->
            ReportCard(games, onConfirm, onDispute)
        }
    }
}

@Composable
private fun ReportCard(games: List<MatchResult>, onConfirm: (List<MatchResult>) -> Unit, onDispute: (List<MatchResult>) -> Unit) {
    // From the confirming player's side: they are each result's opponent.
    val iWon = games.sumOf { it.opponentGames }
    val iLost = games.sumOf { it.submitterGames }
    val reporter = games.first().submittedByName
    val many = games.size > 1

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "$reporter reported ${if (many) "${games.size} games" else "a game"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                when {
                    !many && iWon > iLost -> "You won"
                    !many -> "You lost"
                    else -> "You won $iWon, lost $iLost"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = if (iWon >= iLost) MinnowsColors.Win else MinnowsColors.Loss,
            )
            if (many) {
                // Each game in order: W or L from your side.
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    games.forEach { game -> GameChip(won = game.opponentGames > game.submitterGames) }
                }
            }
            Text(
                games.first().playedAt.take(16).replace('T', ' ') + if (many) " – " + games.last().playedAt.drop(11).take(5) else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onConfirm(games) }, modifier = Modifier.weight(1f)) { Text(if (many) "Confirm all" else "Confirm") }
                OutlinedButton(onClick = { onDispute(games) }, modifier = Modifier.weight(1f)) { Text("Dispute") }
            }
        }
    }
}

@Composable
private fun GameChip(won: Boolean) {
    val color = if (won) MinnowsColors.Win else MinnowsColors.Loss
    Box(Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        Text(if (won) "W" else "L", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}
