package com.poolminnows.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.poolminnows.app.PLAYER_ID
import com.poolminnows.app.canScanQrCodes

/**
 * Casual mode: swipe the card right for "I won", left for "I lost".
 * Match mode: enter the rack score.
 */
@Composable
fun RecordScreen(onSubmit: (opponent: String, myGames: Int, theirGames: Int, onSent: () -> Unit) -> Unit) {
    var opponent by rememberSaveable { mutableStateOf("") }
    var matchMode by rememberSaveable { mutableStateOf(false) }
    var mine by rememberSaveable { mutableStateOf("") }
    var theirs by rememberSaveable { mutableStateOf("") }
    var scanning by rememberSaveable { mutableStateOf(false) }

    val opponentId = opponent.trim().takeIf { PLAYER_ID.matches(it) }
    val myGames = mine.toIntOrNull()
    val theirGames = theirs.toIntOrNull()
    val validScore = myGames != null && theirGames != null && myGames != theirGames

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
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(!matchMode, { matchMode = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Single game") }
            SegmentedButton(matchMode, { matchMode = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Match") }
        }
        if (!matchMode) {
            SwipeResultCard(
                opponent = opponentId,
                onWon = { opponentId?.let { onSubmit(it, 1, 0) {} } },
                onLost = { opponentId?.let { onSubmit(it, 0, 1) {} } },
            )
            // Tap fallback, for accessibility and for anyone who'd rather not swipe.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("or tap:", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { opponentId?.let { onSubmit(it, 0, 1) {} } }, enabled = opponentId != null) {
                    Text("I lost", color = if (opponentId != null) MinnowsColors.Loss else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { opponentId?.let { onSubmit(it, 1, 0) {} } }, enabled = opponentId != null) {
                    Text("I won", color = if (opponentId != null) MinnowsColors.Win else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ScoreField("My racks", mine, { mine = it }, Modifier.weight(1f))
                Text("–", style = MaterialTheme.typography.headlineMedium)
                ScoreField("Their racks", theirs, { theirs = it }, Modifier.weight(1f))
            }
            Button(
                onClick = { onSubmit(opponentId!!, myGames!!, theirGames!!) { mine = ""; theirs = "" } },
                enabled = opponentId != null && validScore,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Submit match") }
        }
        Text(
            "Your opponent confirms the result before it counts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScoreField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value,
        { input -> if (input.length <= 2 && input.all(Char::isDigit)) onChange(input) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
