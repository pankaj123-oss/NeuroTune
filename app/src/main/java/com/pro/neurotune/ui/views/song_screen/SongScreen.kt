package com.pro.neurotune.ui.views.song_screen

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil.compose.rememberAsyncImagePainter
import com.pro.neurotune.R
import com.pro.neurotune.domain.Model.MusicControllerUiState
import com.pro.neurotune.domain.Model.PlayerState
import com.pro.neurotune.domain.Model.Song
import com.pro.neurotune.ui.views.SongEvent
import kotlin.math.abs
import kotlinx.coroutines.launch

val RoundedVinylShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val outer = Path().apply { addOval(Rect(0f, 0f, size.width, size.height)) }
        val hole = size.minDimension * 0.06f
        val inner = Path().apply {
            addOval(
                Rect(
                    size.width / 2 - hole,
                    size.height / 2 - hole,
                    size.width / 2 + hole,
                    size.height / 2 + hole
                )
            )
        }
        return Outline.Generic(Path().apply { op(outer, inner, PathOperation.Difference) })
    }
}

@Composable
fun SongScreen(
    ui: MusicControllerUiState,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onEvent: (SongEvent) -> Unit,
    onBack: () -> Unit
) {
    val song = ui.currentSong
    if (song != null) {
        val offsetY = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()

        val dragProgress = (1f - offsetY.value / 600f).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = offsetY.value
                    alpha = (1f - (offsetY.value / 1200f)).coerceIn(0.2f, 1f)
                }
                .pointerInput(Unit) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var totalX = 0f
                        var totalY = 0f
                        var isDragging = false
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (isDragging) {
                                    val velocityY = tracker.calculateVelocity().y
                                    val shouldDismiss = velocityY > 1000f || offsetY.value > 280f
                                    scope.launch {
                                        if (shouldDismiss) {
                                            offsetY.animateTo(2000f, animationSpec = tween(220, easing = FastOutSlowInEasing))
                                            onBack()
                                        } else {
                                            offsetY.animateTo(0f, animationSpec = tween(250, easing = FastOutSlowInEasing))
                                        }
                                    }
                                }
                                break
                            }
                            val delta = change.position - change.previousPosition
                            totalX += delta.x
                            totalY += delta.y
                            if (!isDragging) {
                                val pastSlop = abs(totalX) > touchSlop || abs(totalY) > touchSlop
                                if (pastSlop && abs(totalX) > abs(totalY)) {
                                    break
                                }
                                if (pastSlop && abs(totalY) > abs(totalX) && totalY > 0) {
                                    isDragging = true
                                }
                            }
                            if (isDragging) {
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val newOffset = (offsetY.value + delta.y).coerceAtLeast(0f)
                                scope.launch { offsetY.snapTo(newOffset) }
                            }
                        }
                    }
                }
        ) {
            SongScreenContent(
                song = song,
                isPlaying = ui.playerState == PlayerState.PLAYING,
                isShuffleEnabled = ui.isShuffleEnabled,
                isRepeatOneEnabled = ui.isRepeatOneEnabled,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onOpenEqualizer = onOpenEqualizer,
                current = ui.currentPosition,
                total = ui.totalDuration,
                onPlayPause = {
                    onEvent(
                        if (ui.playerState == PlayerState.PLAYING)
                            SongEvent.PauseSong
                        else
                            SongEvent.ResumeSong
                    )
                },
                onPrev = { onEvent(SongEvent.SkipToPreviousSong) },
                onNext = { onEvent(SongEvent.SkipToNextSong) },
                onToggleShuffle = { onEvent(SongEvent.ToggleShuffle) },
                onToggleRepeat = { onEvent(SongEvent.ToggleRepeat) },
                onSeek = { pos -> onEvent(SongEvent.SeekSongToPosition(pos.toLong())) },
                onBack = onBack,
                progress = dragProgress
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121429)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nothing is playing", color = White)
                TextButton(onClick = onBack) { Text("Back") }
            }
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun SongScreenContent(
    song: Song,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    isRepeatOneEnabled: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    current: Long,
    total: Long,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeek: (Float) -> Unit,
    onBack: () -> Unit,
    progress: Float = 1f
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121429))
            .padding(WindowInsets.safeDrawing.asPaddingValues())
    ) {
        val isPortrait = maxHeight > maxWidth

        if (isPortrait) {
            PortraitLayout(
                song, isPlaying, isShuffleEnabled, isRepeatOneEnabled, isFavorite, onToggleFavorite, onOpenEqualizer, current, total,
                onPlayPause, onPrev, onNext, onToggleShuffle, onToggleRepeat, onSeek, onBack, progress
            )
        } else {
            LandscapeLayout(
                song, isPlaying, isShuffleEnabled, isRepeatOneEnabled, isFavorite, onToggleFavorite, onOpenEqualizer, current, total,
                onPlayPause, onPrev, onNext, onToggleShuffle, onToggleRepeat, onSeek, onBack, progress
            )
        }
    }
}

@Composable
private fun PortraitLayout(
    song: Song,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    isRepeatOneEnabled: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    current: Long,
    total: Long,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeek: (Float) -> Unit,
    onBack: () -> Unit,
    progress: Float = 1f
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp, bottom = 4.dp)
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(White.copy(alpha = 0.45f))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Back",
                    tint = White,
                    modifier = Modifier.size(32.dp)
                )
            }
            IconButton(onClick = onOpenEqualizer) {
                Icon(
                    imageVector = Icons.Default.Equalizer,
                    contentDescription = "Equalizer",
                    tint = White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            AlbumArt(
                painter = rememberAsyncImagePainter(song.albumArtUri),
                isPlaying = isPlaying,
                progress = progress,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
            )
        }

        SongInfo(song = song, isFavorite = isFavorite, onToggleFavorite = onToggleFavorite)
        Spacer(Modifier.height(16.dp))
        PlayerSeekBar(current, total, onSeek)
        Spacer(Modifier.height(16.dp))
        PlayerControls(
            onPrev = onPrev,
            onNext = onNext,
            onPlayPause = onPlayPause,
            isPlaying = isPlaying,
            isShuffleEnabled = isShuffleEnabled,
            isRepeatOneEnabled = isRepeatOneEnabled,
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LandscapeLayout(
    song: Song,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    isRepeatOneEnabled: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    current: Long,
    total: Long,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeek: (Float) -> Unit,
    onBack: () -> Unit,
    progress: Float = 1f
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp, bottom = 4.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(White.copy(alpha = 0.45f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Back",
                        tint = White
                    )
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(
                        imageVector = Icons.Default.Equalizer,
                        contentDescription = "Equalizer",
                        tint = White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            AlbumArt(
                painter = rememberAsyncImagePainter(song.albumArtUri),
                isPlaying = isPlaying,
                progress = progress,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            SongInfo(song = song, isFavorite = isFavorite, onToggleFavorite = onToggleFavorite)
            Spacer(Modifier.height(12.dp))
            PlayerSeekBar(current, total, onSeek)
            Spacer(Modifier.height(12.dp))
            PlayerControls(
                onPrev = onPrev,
                onNext = onNext,
                onPlayPause = onPlayPause,
                isPlaying = isPlaying,
                isShuffleEnabled = isShuffleEnabled,
                isRepeatOneEnabled = isRepeatOneEnabled,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat
            )
        }
    }
}

@Composable
fun SongInfo(
    song: Song,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) Color.Red else White
            )
        }
    }
}

@Composable
fun PlayerSeekBar(
    current: Long,
    total: Long,
    onSeek: (Float) -> Unit
) {
    var sliderPosition by remember { mutableFloatStateOf(current.toFloat()) }
    var isUserSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(current, isUserSeeking) {
        if (!isUserSeeking) {
            sliderPosition = current.toFloat()
        }
    }

    val maxRange = if (total > 0L) total.toFloat() else 1f

    Slider(
        value = sliderPosition.coerceIn(0f, maxRange),
        valueRange = 0f..maxRange,
        onValueChange = {
            isUserSeeking = true
            sliderPosition = it
        },
        onValueChangeFinished = {
            isUserSeeking = false
            onSeek(sliderPosition)
        },
        colors = SliderDefaults.colors(
            thumbColor = Color(0xFF2F80ED),
            activeTrackColor = Color(0xFF2F80ED),
            inactiveTrackColor = White.copy(alpha = 0.2f)
        )
    )

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = sliderPosition.toLong().toTime(),
            color = White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = total.toTime(),
            color = White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun PlayerControls(
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit,
    isPlaying: Boolean,
    isShuffleEnabled: Boolean,
    isRepeatOneEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                modifier = Modifier.size(24.dp),
                tint = if (isShuffleEnabled) Color(0xFF2F80ED) else White.copy(alpha = 0.4f)
            )
        }

        IconButton(
            onClick = onPrev,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.baseline_skip_previous_24),
                contentDescription = "Previous",
                modifier = Modifier.size(36.dp),
                tint = White
            )
        }

        IconButton(
            onClick = onPlayPause,
            modifier = Modifier.size(72.dp)
        ) {
            Icon(
                painter = painterResource(
                    if (isPlaying) R.drawable.baseline_pause_24
                    else R.drawable.baseline_play_arrow_24
                ),
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(56.dp),
                tint = White
            )
        }

        IconButton(
            onClick = onNext,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.baseline_skip_next_24),
                contentDescription = "Next",
                modifier = Modifier.size(36.dp),
                tint = White
            )
        }

        IconButton(
            onClick = onToggleRepeat,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (isRepeatOneEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Repeat",
                modifier = Modifier.size(24.dp),
                tint = if (isRepeatOneEnabled) Color(0xFF2F80ED) else White.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun AlbumArt(
    painter: Painter,
    isPlaying: Boolean,
    progress: Float = 1f,
    modifier: Modifier = Modifier
) {
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            rotation.animateTo(
                targetValue = rotation.value + 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            rotation.stop()
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val clampedProgress = progress.coerceIn(0f, 1f)

        val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val miniSizePx = with(density) { 44.dp.toPx() }
        val targetScale = (miniSizePx / fullWidthPx).coerceIn(0.12f, 0.35f)
        val scale = lerp(targetScale, 1f, clampedProgress)

        val shiftX = with(density) { -(fullWidthPx * 0.40f) }
        val translationX = lerp(shiftX, 0f, clampedProgress)

        val shiftY = with(density) { (fullHeightPx * 0.50f) }
        val translationY = lerp(shiftY, 0f, clampedProgress)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.translationX = translationX
                    this.translationY = translationY
                }
                .clip(RoundedVinylShape)
        ) {
            Image(
                painter = painterResource(R.drawable.vinyl_background),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().rotate(rotation.value)
            )

            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize(0.55f)
                    .align(Alignment.Center)
                    .clip(RoundedVinylShape)
                    .rotate(rotation.value)
            )
        }
    }
}

fun Long.toTime(): String {
    val m = this / 1000 / 60
    val s = this / 1000 % 60
    return "%02d:%02d".format(m, s)
}
