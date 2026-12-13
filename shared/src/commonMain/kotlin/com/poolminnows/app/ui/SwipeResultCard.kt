package com.poolminnows.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val CardShape = RoundedCornerShape(28.dp)

/**
 * Swipe right for "I won", left for "I lost". The card tilts and tints toward
 * the result as it moves; letting go past the threshold submits, anything less
 * springs back. A haptic tick marks the point where releasing would submit.
 */
@Composable
fun SwipeResultCard(
    opponent: String?,
    onWon: () -> Unit,
    onLost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val enabled = opponent != null

    BoxWithConstraints(modifier.fillMaxWidth().height(260.dp)) {
        val width = constraints.maxWidth.toFloat()
        val threshold = width * 0.3f
        val progress = (offsetX.value / threshold).coerceIn(-1f, 1f)
        val surface = MaterialTheme.colorScheme.surfaceContainerHigh
        val tint = if (progress >= 0) MinnowsColors.Win else MinnowsColors.Loss

        // Revealed behind the card as it slides away.
        Row(
            Modifier.fillMaxSize().clip(CardShape).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ResultLabel("I WON", MinnowsColors.Win, visible = progress > 0)
            ResultLabel("I LOST", MinnowsColors.Loss, visible = progress < 0)
        }

        Box(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer { rotationZ = progress * 6f }
                .clip(CardShape)
                .background(lerp(surface, tint, abs(progress) * 0.35f))
                .border(2.dp, lerp(MaterialTheme.colorScheme.outlineVariant, tint, abs(progress)), CardShape)
                .pointerInput(enabled, width) {
                    if (!enabled) return@pointerInput
                    var pastThreshold = false
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val x = offsetX.value
                                when {
                                    x > threshold -> {
                                        offsetX.animateTo(width * 1.4f, tween(180))
                                        onWon()
                                        offsetX.snapTo(0f)
                                    }
                                    x < -threshold -> {
                                        offsetX.animateTo(-width * 1.4f, tween(180))
                                        onLost()
                                        offsetX.snapTo(0f)
                                    }
                                    else -> offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                }
                            }
                        },
                        onDragCancel = { scope.launch { offsetX.animateTo(0f) } },
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount)
                            val nowPast = abs(offsetX.value) > threshold
                            if (nowPast && !pastThreshold) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            pastThreshold = nowPast
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (opponent == null) {
                    Text("Pick an opponent", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Scan their code or type their player id",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text("vs", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(opponent, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Text("← I lost", color = MinnowsColors.Loss, style = MaterialTheme.typography.labelLarge)
                        Text("I won →", color = MinnowsColors.Win, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultLabel(text: String, color: androidx.compose.ui.graphics.Color, visible: Boolean) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.graphicsLayer { alpha = if (visible) 1f else 0f },
    )
}
