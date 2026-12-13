package com.poolminnows.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.PLAYER_ID
import com.poolminnows.app.Tally
import com.poolminnows.app.canScanQrCodes

/**
 * Every game is recorded on its own: swipe right for "I won", left for "I lost".
 * Nobody decides up front how many games they'll play; the server groups a run
 * of games against the same opponent into a session.
 */
@Composable
fun RecordScreen(tally: Tally?, onGame: (opponent: String, won: Boolean) -> Unit) {
    var opponent by rememberSaveable { mutableStateOf("") }
    var scanning by rememberSaveable { mutableStateOf(false) }
    val opponentId = opponent.trim().takeIf { PLAYER_ID.matches(it) }

    if (scanning) {
        ScanCodeDialog(
            onScanned = { opponent = it; scanning = false },
            onDismiss = { scanning = false },
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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

        SwipeResultCard(
            opponent = opponentId,
            onWon = { opponentId?.let { onGame(it, true) } },
            onLost = { opponentId?.let { onGame(it, false) } },
        )

        // Tap fallback, for accessibility and for anyone who'd rather not swipe.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("or tap:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { opponentId?.let { onGame(it, false) } }, enabled = opponentId != null) {
                Text("I lost", color = if (opponentId != null) MinnowsColors.Loss else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { opponentId?.let { onGame(it, true) } }, enabled = opponentId != null) {
                Text("I won", color = if (opponentId != null) MinnowsColors.Win else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        tally?.takeIf { it.opponentId == opponentId }?.let { RunningTally(it) }

        Text(
            "Record each game as you finish it. Back-to-back games against the same opponent count as one session.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RunningTally(tally: Tally) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("This session vs ${tally.opponentId}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${tally.won}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MinnowsColors.Win)
            Text("–", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${tally.lost}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MinnowsColors.Loss)
        }
    }
}
