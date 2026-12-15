package com.poolminnows.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.PLAYER_ID
import com.poolminnows.app.Tally
import com.poolminnows.app.canScanQrCodes

/**
 * Every game is recorded on its own: swipe right for "I won", left for "I lost".
 * Nobody decides up front how many games they'll play; the server groups a run
 * of games against the same opponent into a session. The scoreboard above the
 * card counts tonight's games against the current opponent.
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
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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

        if (opponentId != null) {
            Scoreboard(tally?.takeIf { it.opponentId == opponentId } ?: Tally(opponentId))
        }

        // The card takes whatever room is left: a big target to swipe at the table.
        SwipeResultCard(
            opponent = opponentId,
            onWon = { opponentId?.let { onGame(it, true) } },
            onLost = { opponentId?.let { onGame(it, false) } },
            modifier = Modifier.weight(1f).heightIn(min = 200.dp),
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
    }
}

/** Tonight's score against this opponent, like the board on the wall. */
@Composable
private fun Scoreboard(tally: Tally) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScoreSide("You", tally.won, MinnowsColors.Win, Modifier.weight(1f))
        Text("–", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 20.dp))
        ScoreSide(tally.opponentName, tally.lost, MinnowsColors.Loss, Modifier.weight(1f))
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
