package com.poolminnows.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.UiState
import kotlin.math.roundToInt

@Composable
fun RankingsScreen(state: UiState) {
    val me = state.session?.playerId
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (state.leaderboard.isEmpty()) {
            item { Text("No rated players yet.", Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        itemsIndexed(state.leaderboard, key = { _, it -> it.playerId }) { index, standing ->
            val isMe = standing.playerId == me
            val nameColor = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${index + 1}",
                    Modifier.width(36.dp),
                    color = if (index < 3) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Column(Modifier.weight(1f)) {
                    Text(standing.displayName, color = nameColor, fontWeight = if (isMe) FontWeight.Bold else FontWeight.Normal)
                    Text("${standing.gamesPlayed} games", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${standing.rating.roundToInt()}", color = nameColor, style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
