package com.pro.neurotune

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pro.neurotune.domain.Model.PlayerState
import com.pro.neurotune.service.MusicService
import com.pro.neurotune.ui.views.NeuroTuneHomeView
import com.pro.neurotune.ui.views.NeuroTuneViewModel
import com.pro.neurotune.ui.views.SongEvent
import com.pro.neurotune.ui.views.song_screen.EqualizerDialog
import com.pro.neurotune.ui.views.song_screen.SongScreen
import com.pro.neurotune.ui.views.state_screens.SplashScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: NeuroTuneViewModel by viewModels()
    private var musicService: MusicService? = null
    private var navController: NavHostController? = null
    private var isServiceBound = false
    private val serviceReady = mutableStateOf(false)
    private var hasRestoredPlayback = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val service = (binder as MusicService.MusicBinder).getService()
            musicService = service
            isServiceBound = true
            serviceReady.value = true
            service.onPlaybackStateChanged = { state ->
                viewModel.acceptPlaybackState(state)
            }
            service.refreshPlaybackState()
            viewModel.musicControllerUiState.value.currentSong?.let { song ->
                service.setCurrentSongFavorite(song.id, viewModel.isFavorite(song.id))
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService?.onPlaybackStateChanged = null
            musicService = null
            isServiceBound = false
            serviceReady.value = false
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) Log.e("Permission", "Notification permission denied")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(android.graphics.Color.parseColor("#121429"))
        setContent {
            var showEqualizerDialog by remember { mutableStateOf(false) }
            val playbackState by viewModel.musicControllerUiState.collectAsState()
            val savedPlaybackState by viewModel.lastPlayedState.collectAsState()
            val librarySongs by viewModel.songs.collectAsState()
            val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()
            val controller = rememberNavController()
            navController = controller

            val currentSong = playbackState.currentSong
            LaunchedEffect(
                serviceReady.value,
                savedPlaybackState.isShuffle,
                savedPlaybackState.isRepeatOne
            ) {
                if (serviceReady.value) {
                    musicService?.restorePlaybackModes(
                        shuffleEnabled = savedPlaybackState.isShuffle,
                        repeatOneEnabled = savedPlaybackState.isRepeatOne
                    )
                }
            }

            LaunchedEffect(serviceReady.value, librarySongs.size, savedPlaybackState.songId) {
                if (serviceReady.value && !hasRestoredPlayback && librarySongs.isNotEmpty() &&
                    savedPlaybackState.songId >= 0L
                ) {
                    hasRestoredPlayback = true
                    musicService?.restorePlayback(
                        songs = librarySongs,
                        songId = savedPlaybackState.songId,
                        positionMs = savedPlaybackState.position,
                        shuffleEnabled = savedPlaybackState.isShuffle,
                        repeatOneEnabled = savedPlaybackState.isRepeatOne
                    )
                }
            }
            LaunchedEffect(currentSong?.id, favoriteSongIds) {
                currentSong?.let { song ->
                    musicService?.setCurrentSongFavorite(song.id, viewModel.isFavorite(song.id))
                }
            }

            NavHost(
                navController = controller,
                startDestination = if (intent?.action == ACTION_OPEN_NOW_PLAYING) {
                    "SongScreen"
                } else {
                    "SplashScreen"
                }
            ) {
                composable("SplashScreen") {
                    SplashScreen(
                        onSplashFinished = {
                            controller.navigate("NeuroTuneOffline") {
                                popUpTo("SplashScreen") { inclusive = true }
                            }
                        }
                    )
                }

                composable("NeuroTuneOffline") {
                    NeuroTuneHomeView(
                        viewModel = viewModel,
                        onSongClick = { song ->
                            musicService?.playQueue(librarySongs, song)
                        },
                        onPlaylistSongClick = { playlistSongs, song ->
                            musicService?.playQueue(playlistSongs, song)
                        },
                        onAudioPermissionResolved = { requestPermissionForNotification() },
                        onNavigateToSongScreen = {
                            if (playbackState.currentSong != null) {
                                controller.navigate("SongScreen")
                            } else {
                                librarySongs.firstOrNull()?.let { song ->
                                    musicService?.playQueue(librarySongs, song)
                                    controller.navigate("SongScreen")
                                }
                            }
                        },
                        onPlayPauseToggle = {
                            if (playbackState.playerState == PlayerState.PLAYING) {
                                musicService?.pause()
                            } else {
                                musicService?.play()
                            }
                        },
                        onEvent = ::onSongEvent,
                        onOpenEqualizer = { showEqualizerDialog = true }
                    )
                }

                composable("SongScreen") {
                    val musicUiState = playbackState
                    val currentSong = musicUiState.currentSong
                    SongScreen(
                        ui = musicUiState,
                        isFavorite = musicUiState.isFavorite,
                        onToggleFavorite = {
                            if (currentSong != null) {
                                musicService?.toggleCurrentFavorite()
                            }
                        },
                        onOpenEqualizer = { showEqualizerDialog = true },
                        onEvent = ::onSongEvent,
                        onBack = { controller.popBackStack() }
                    )
                }
            }

            if (showEqualizerDialog) {
                EqualizerDialog(
                    audioEffectsManager = musicService?.getAudioEffectsManager(),
                    onDismiss = { showEqualizerDialog = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_OPEN_NOW_PLAYING) {
            navController?.navigate("SongScreen") { launchSingleTop = true }
        }
    }

    override fun onStart() {
        super.onStart()
        bindService(
            Intent(this, MusicService::class.java).setAction(MusicService.ACTION_LOCAL_BIND),
            serviceConnection,
            BIND_AUTO_CREATE
        )
    }

    override fun onStop() {
        musicService?.onPlaybackStateChanged = null
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
        super.onStop()
    }

    private fun onSongEvent(event: SongEvent) {
        val service = musicService ?: return
        when (event) {
            SongEvent.PauseSong -> service.pause()
            SongEvent.ResumeSong -> service.play()
            is SongEvent.SeekSongToPosition -> service.seekTo(event.position)
            SongEvent.SkipToNextSong -> service.skipToNext()
            SongEvent.SkipToPreviousSong -> service.skipToPrevious()
            SongEvent.ToggleShuffle ->
                service.setShuffleEnabled(!viewModel.musicControllerUiState.value.isShuffleEnabled)
            SongEvent.ToggleRepeat ->
                service.setRepeatOneEnabled(!viewModel.musicControllerUiState.value.isRepeatOneEnabled)
        }
    }

    private fun requestPermissionForNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val ACTION_OPEN_NOW_PLAYING = "com.pro.neurotune.action.OPEN_NOW_PLAYING"
    }
}
