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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = constraints.maxWidth.toFloat()
        val threshold = width * 0.3f
        val progress = (offsetX.value / threshold).coerceIn(-1f, 1f)
        val tint = if (progress >= 0) MinnowsColors.Win else MinnowsColors.Loss
        // The cloth stays green; the rail lights up and a stamp fades in instead
        // (tinting green felt toward coral just turns it brown).
        val cloth = if (enabled) {
            Brush.radialGradient(listOf(MinnowsColors.ClothLight, MinnowsColors.ClothDark))
        } else {
            Brush.radialGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainer))
        }
        val rail = if (enabled) lerp(MinnowsColors.Rail, tint, abs(progress)) else MaterialTheme.colorScheme.outlineVariant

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
                .background(cloth)
                .border(6.dp, rail, CardShape)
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
                                    else -> offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy * 2))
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
            if (enabled) {
                Text(
                    if (progress >= 0) "I WON" else "I LOST",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    color = tint,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 36.dp)
                        .graphicsLayer { alpha = abs(progress); rotationZ = -progress * 8f }
                        .border(4.dp, tint, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (opponent == null) {
                    Text("Pick an opponent", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Scan their code or type their player id",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text("Game over?", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.75f))
                    Text("Swipe the result", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                        Text("← I lost", color = Color(0xFFFFC2B8), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("I won →", color = Color(0xFFB8FFE6), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultLabel(text: String, color: Color, visible: Boolean) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.graphicsLayer { alpha = if (visible) 1f else 0f },
    )
}
