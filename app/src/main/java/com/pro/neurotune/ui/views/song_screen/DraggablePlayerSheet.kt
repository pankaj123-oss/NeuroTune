package com.pro.neurotune.ui.views.song_screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlinx.coroutines.launch

object PlayerSheetDimens {
    val MiniPlayerHeight = 72.dp
    val NavigationBarHeight = 80.dp
}

@Composable
fun DraggablePlayerSheet(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    collapsedContent: @Composable () -> Unit,
    expandedContent: @Composable (progress: Float) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val fraction = remember { Animatable(if (expanded) 1f else 0f) }
    var dragging by remember { mutableStateOf(false) }

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val miniPx = with(density) { PlayerSheetDimens.MiniPlayerHeight.toPx() }
            val bottomChromePx = with(density) {
                PlayerSheetDimens.NavigationBarHeight.toPx() +
                    WindowInsets.navigationBars.getBottom(this).toFloat()
            }
            val travelPx = (screenPx - miniPx - bottomChromePx).coerceAtLeast(1f)

            LaunchedEffect(expanded, dragging) {
                if (!dragging) {
                    fraction.animateTo(
                        targetValue = if (expanded) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = 340,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            }

            val progress = fraction.value.coerceIn(0f, 1f)
            val visiblePx = lerp(miniPx, screenPx, progress)
            val bottomGapPx = lerp(bottomChromePx, 0f, progress)
            val cornerRadius = lerp(20f, 0f, progress)

            // Scrim backdrop when expanding
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f * progress))
                        .clickable(enabled = progress > 0.5f) {
                            onExpandedChange(false)
                        }
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = with(density) { bottomGapPx.toDp() })
                    .fillMaxWidth()
                    .height(with(density) { visiblePx.toDp() })
                    .clip(RoundedCornerShape(topStart = cornerRadius.dp, topEnd = cornerRadius.dp))
                    .background(Color(0xFF121429))
                    .playerSheetDrag(
                        onDragStart = { dragging = true },
                        onDrag = { dy ->
                            val next = (fraction.value - dy / travelPx).coerceIn(0f, 1f)
                            scope.launch { fraction.snapTo(next) }
                        },
                        onDragEnd = { velocityY ->
                            val shouldExpand = when {
                                velocityY < -1200f -> true
                                velocityY > 1200f -> false
                                else -> fraction.value > 0.45f
                            }
                            dragging = false
                            onExpandedChange(shouldExpand)
                            scope.launch {
                                fraction.animateTo(
                                    targetValue = if (shouldExpand) 1f else 0f,
                                    animationSpec = tween(
                                        durationMillis = 320,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        },
                        onDragCancel = { dragging = false }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .measureAtFullHeight(screenPx.toInt())
                        .graphicsLayer { alpha = if (progress < 0.05f) 0f else 1f }
                ) {
                    expandedContent(progress)
                }

                if (progress < 0.98f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = (1f - progress * 1.35f).coerceIn(0f, 1f)
                            }
                    ) {
                        collapsedContent()
                    }
                }
            }
        }
    }
}

private fun Modifier.measureAtFullHeight(fullHeightPx: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.maxWidth,
            maxWidth = constraints.maxWidth,
            minHeight = fullHeightPx,
            maxHeight = fullHeightPx
        )
    )
    layout(constraints.maxWidth, constraints.maxHeight.coerceAtLeast(0)) {
        placeable.place(0, 0)
    }
}

private fun Modifier.playerSheetDrag(
    onDragStart: () -> Unit,
    onDrag: (dy: Float) -> Unit,
    onDragEnd: (velocityY: Float) -> Unit,
    onDragCancel: () -> Unit
): Modifier = pointerInput(Unit) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(
            requireUnconsumed = false,
            pass = PointerEventPass.Initial
        )
        val tracker = VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        var totalX = 0f
        var totalY = 0f
        var dragging = false
        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (dragging) {
                    onDragEnd(tracker.calculateVelocity().y)
                }
                break
            }
            val delta = change.position - change.previousPosition
            totalX += delta.x
            totalY += delta.y
            if (!dragging) {
                val pastSlop = abs(totalX) > touchSlop || abs(totalY) > touchSlop
                if (pastSlop && abs(totalX) > abs(totalY)) {
                    onDragCancel()
                    break
                }
                if (pastSlop && abs(totalY) > abs(totalX)) {
                    dragging = true
                    onDragStart()
                }
            }
            if (dragging) {
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                onDrag(delta.y)
            }
        }
    }
}
