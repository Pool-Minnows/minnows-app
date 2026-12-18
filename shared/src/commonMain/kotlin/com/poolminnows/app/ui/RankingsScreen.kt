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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poolminnows.app.UiState
import com.poolminnows.app.api.MatchResult
import kotlin.math.roundToInt

/** Everyone's rating. Updates live as games are confirmed; pull down to refresh by hand. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingsScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onConfirm: (List<MatchResult>) -> Unit,
    onDispute: (List<MatchResult>) -> Unit,
) {
    val me = state.session?.playerId
    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            // Games waiting for your answer show on every tab, so they're never missed.
            items(state.awaitingMe.groupBy { it.submittedBy }.values.toList(), key = { "report-" + it.first().submittedBy }) { games ->
                Box(Modifier.padding(top = 12.dp).animateItem()) { ReportCard(games, onConfirm, onDispute) }
            }
            item(key = "live") { LiveStatus(state.live) }
            if (state.leaderboard.isEmpty()) {
                item { Text("No rated players yet.", Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            itemsIndexed(state.leaderboard, key = { _, it -> it.playerId }) { index, standing ->
                val isMe = standing.playerId == me
                val nameColor = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                // animateItem: when a result moves someone up or down, their row slides to its new place.
                Column(Modifier.animateItem()) {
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
    }
}

/** A small marker saying whether the list is updating by itself. */
@Composable
private fun LiveStatus(live: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (live) MinnowsColors.Win else MaterialTheme.colorScheme.onSurfaceVariant
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(
            if (live) "Live" else "Not live · pull down to refresh",
            Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}
