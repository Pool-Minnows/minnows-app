package com.poolminnows.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.poolminnows.app.UiState
import com.poolminnows.app.api.MatchResult

@Composable
fun ConfirmScreen(state: UiState, onConfirm: (MatchResult) -> Unit, onDispute: (MatchResult) -> Unit) {
    if (state.awaitingMe.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
            Text("Nothing to confirm.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.awaitingMe, key = { it.id }) { result ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${result.submittedBy} reported", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // From the confirming player's point of view.
                    val won = result.opponentGames > result.submitterGames
                    Text(
                        "You ${if (won) "won" else "lost"} ${result.opponentGames}–${result.submitterGames}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (won) MinnowsColors.Win else MinnowsColors.Loss,
                    )
                    Text(result.playedAt.take(16).replace('T', ' '), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { onConfirm(result) }, modifier = Modifier.weight(1f)) { Text("Confirm") }
                        OutlinedButton(onClick = { onDispute(result) }, modifier = Modifier.weight(1f)) { Text("Dispute") }
                    }
                }
            }
        }
    }
}
