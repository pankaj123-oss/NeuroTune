    package com.pro.neurotune.ui.views.song_screen


    import android.annotation.SuppressLint
    import androidx.compose.animation.core.Animatable
    import androidx.compose.animation.core.LinearEasing
    import androidx.compose.animation.core.RepeatMode
    import androidx.compose.animation.core.infiniteRepeatable
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.Image
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.BoxWithConstraints
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.WindowInsets
    import androidx.compose.foundation.layout.asPaddingValues
    import androidx.compose.foundation.layout.aspectRatio
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.safeDrawing
    import androidx.compose.foundation.layout.size
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.rounded.KeyboardArrowDown
    import androidx.compose.material3.Icon
    import androidx.compose.material3.IconButton
    import androidx.compose.material3.Slider
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.LaunchedEffect
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.draw.rotate
    import androidx.compose.ui.geometry.Rect
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.Color.Companion.White
    import androidx.compose.ui.graphics.Outline
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.PathOperation
    import androidx.compose.ui.graphics.Shape
    import androidx.compose.ui.graphics.painter.Painter
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.res.vectorResource
    import androidx.compose.ui.unit.Density
    import androidx.compose.ui.unit.LayoutDirection
    import androidx.compose.ui.unit.dp
    import androidx.wear.compose.material.MaterialTheme
    import coil.compose.rememberAsyncImagePainter
    import com.pro.neurotune.domain.Model.MusicControllerUiState
    import com.pro.neurotune.domain.Model.Song
    import com.pro.neurotune.R
    import com.pro.neurotune.ui.views.NeuroTuneViewModel
    import com.pro.neurotune.ui.views.SongEvent

    enum class PlayerState {
        PLAYING,
        PAUSED,
        STOPPED
    }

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
        onEvent: (SongEvent) -> Unit,
        onBack: () -> Unit
    ) {
        ui.currentSong?.let {
            SongScreenContent(
                song = it,
                isPlaying = ui.playerState == PlayerState.PLAYING,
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
                onSeek = { pos -> onEvent(SongEvent.SeekSongToPosition(pos.toLong())) },
                onBack = onBack
            )
        }
    }

    @SuppressLint("UnusedBoxWithConstraintsScope")
    @Composable
    fun SongScreenContent(
        song: Song,
        isPlaying: Boolean,
        current: Long,
        total: Long,
        onPlayPause: () -> Unit,
        onPrev: () -> Unit,
        onNext: () -> Unit,
        onSeek: (Float) -> Unit,
        onBack: () -> Unit
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colors.background)
                .padding(WindowInsets.safeDrawing.asPaddingValues())
        ) {
            val isPortrait = maxHeight > maxWidth

            if (isPortrait) {
                PortraitLayout(
                    song, isPlaying, current, total,
                    onPlayPause, onPrev, onNext, onSeek, onBack
                )
            } else {
                LandscapeLayout(
                    song, isPlaying, current, total,
                    onPlayPause, onPrev, onNext, onSeek, onBack
                )
            }
        }
    }


    @Composable
    private fun PortraitLayout(
        song: Song,
        isPlaying: Boolean,
        current: Long,
        total: Long,
        onPlayPause: () -> Unit,
        onPrev: () -> Unit,
        onNext: () -> Unit,
        onSeek: (Float) -> Unit,
        onBack: () -> Unit
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {

            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.KeyboardArrowDown,
                    null,
                    tint = White)
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                AlbumArt(
                    painter = rememberAsyncImagePainter(song.albumArtUri),
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }

            SongInfo(song)
            PlayerSeekBar(current, total, onSeek)
            PlayerControls(onPrev, onNext, onPlayPause, isPlaying)
            Spacer(Modifier.height(12.dp))
        }
    }

    @Composable
    private fun LandscapeLayout(
        song: Song,
        isPlaying: Boolean,
        current: Long,
        total: Long,
        onPlayPause: () -> Unit,
        onPrev: () -> Unit,
        onNext: () -> Unit,
        onSeek: (Float) -> Unit,
        onBack: () -> Unit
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
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.KeyboardArrowDown,
                        null,
                        tint = White)
                }

                AlbumArt(
                    painter = rememberAsyncImagePainter(song.albumArtUri),
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .aspectRatio(1f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                SongInfo(song)
                PlayerSeekBar(current, total, onSeek)
                PlayerControls(onPrev, onNext, onPlayPause, isPlaying)
            }
        }
    }

    @Composable
    fun SongInfo(song: Song) {
        Text(song.title, style = MaterialTheme.typography.title2, color = White)
        Text(
            song.artist,
            style = MaterialTheme.typography.body2,
            color = White.copy(0.6f)
        )
    }
    @Composable
    fun PlayerSeekBar(
        current: Long,
        total: Long,
        onSeek: (Float) -> Unit
    ) {
        var sliderPosition by remember { mutableStateOf(current.toFloat()) }
        var isUserSeeking by remember { mutableStateOf(false) }

        LaunchedEffect(current, isUserSeeking) {
            if (!isUserSeeking) {
                sliderPosition = current.toFloat()
            }
        }

        Slider(
            value = sliderPosition,
            valueRange = 0f..total.toFloat(),
            onValueChange = {
                isUserSeeking = true
                sliderPosition = it
            },
            onValueChangeFinished = {
                isUserSeeking = false
                onSeek(sliderPosition)
            }
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(sliderPosition.toLong().toTime(), color = White)
            Text(total.toTime(), color = White)
        }
    }




    @Composable
    fun PlayerControls(
        onPrev: () -> Unit,
        onNext: () -> Unit,
        onPlayPause: () -> Unit,
        isPlaying: Boolean
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrev) {
                Icon(ImageVector.vectorResource(R.drawable.baseline_skip_previous_24),
                    null,
                    tint = White)
            }

            IconButton(onClick = onPlayPause) {
                Icon(
                    painterResource(
                        if (isPlaying) R.drawable.baseline_pause_24
                        else R.drawable.baseline_play_arrow_24
                    ),
                    null,
                    modifier = Modifier.size(64.dp),
                    tint = White
                )
            }

            IconButton(onClick = onNext) {
                Icon(ImageVector.vectorResource(R.drawable.baseline_skip_next_24), null,tint = White)
            }
        }
    }



    @Composable
    fun AlbumArt(
        painter: Painter,
        isPlaying: Boolean,
        modifier: Modifier = Modifier
    ) {
        val rotation = remember { Animatable(0f) }

        LaunchedEffect(isPlaying) {
            if (isPlaying) {
                rotation.animateTo(
                    targetValue = rotation.value + 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(3000,
                            easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    )
                )
            } else {
                rotation.stop()
            }
        }

        Box(
            modifier = modifier.clip(RoundedVinylShape)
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




    fun Long.toTime(): String {
        val m = this / 1000 / 60
        val s = this / 1000 % 60
        return "%02d:%02d".format(m, s)
    }




