package com.pro.neurotune.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioRecord.ERROR_BAD_VALUE
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.pro.neurotune.MainActivity
import com.pro.neurotune.R
import com.pro.neurotune.data.local.dao.SongDao
import com.pro.neurotune.data.local.entity.FavoriteSongEntity
import com.pro.neurotune.domain.Model.MusicControllerUiState
import com.pro.neurotune.domain.Model.PlayerState
import com.pro.neurotune.domain.Model.Song
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
@OptIn(UnstableApi::class)
class MusicService : MediaSessionService() {

    @Inject
    lateinit var songDao: SongDao

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private var audioEffectsManager: AudioEffectsManager? = null

    private var queue: List<Song> = emptyList()
    private var favoriteSongIds: Set<Long> = emptySet()
    private var currentFavoriteSongId: Long? = null
    private var isCurrentSongFavorite = false
    private var effectsSessionId: Int = ERROR_BAD_VALUE

    private val favoriteCommand = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
    private val binder = MusicBinder()

    var onPlaybackStateChanged: ((MusicControllerUiState) -> Unit)? = null

    private val progressHandler = Handler(Looper.getMainLooper())
    private val progressUpdater = object : Runnable {
        override fun run() {
            publishPlaybackState()
            if (::player.isInitialized && player.isPlaying) {
                progressHandler.postDelayed(this, PROGRESS_UPDATE_MS)
            }
        }
    }

    inner class MusicBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    // ==========================================
    // Lifecycle & Binding
    // ==========================================

    override fun onBind(intent: Intent?): IBinder? {
        return if (intent?.action == ACTION_LOCAL_BIND) binder else super.onBind(intent)
    }

    override fun onCreate() {
        super.onCreate()
        setupNotificationChannel()
        setupNotificationProvider()
        setupExoPlayer()
        setupMediaSession()
        publishPlaybackState()
        observeFavorites()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        progressHandler.removeCallbacksAndMessages(null)
        onPlaybackStateChanged = null
        serviceScope.cancel()
        audioEffectsManager?.release()
        audioEffectsManager = null
        effectsSessionId = ERROR_BAD_VALUE
        mediaSession?.release()
        mediaSession = null
        if (::player.isInitialized) {
            player.release()
        }
        queue = emptyList()
        favoriteSongIds = emptySet()
        super.onDestroy()
    }

    // ==========================================
    // Initialization Helpers
    // ==========================================

    private fun setupNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PLAYBACK_NOTIFICATION_CHANNEL_ID,
                getString(R.string.playback_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun setupNotificationProvider() {
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PLAYBACK_NOTIFICATION_CHANNEL_ID)
                .setChannelName(R.string.playback_notification_channel)
                .build()
        )
    }

    private fun setupExoPlayer() {
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) {
                        syncFavoriteWithCurrentTrack()
                        publishPlaybackState()
                        updateMediaButtonPreferences()
                        if (player.isPlaying) scheduleProgressUpdates()
                        else progressHandler.removeCallbacks(progressUpdater)
                    }

                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        attachAudioEffects()
                    }
                })
            }
    }

    private fun setupMediaSession() {
        val sessionIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_NOW_PLAYING
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionIntent)
            .setMediaButtonPreferences(mediaButtonPreferences())
            .setCallback(sessionCallback)
            .build()
        mediaSession = session
        addSession(session)
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(favoriteCommand)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setMediaButtonPreferences(mediaButtonPreferences())
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_TOGGLE_FAVORITE) {
                toggleCurrentFavorite()
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    private fun startServiceIfNecessary() {
        ContextCompat.startForegroundService(this, Intent(this, MusicService::class.java))
    }

    // ==========================================
    // Public Playback Controls
    // ==========================================

    fun playQueue(songs: List<Song>, selectedSong: Song) {
        if (songs.isEmpty()) return
        startServiceIfNecessary()
        queue = songs.toList()
        val startIndex = queue.indexOfFirst { it.id == selectedSong.id }.takeIf { it >= 0 } ?: 0
        player.setMediaItems(queue.map(::toMediaItem), startIndex, 0L)
        player.prepare()
        player.play()
        syncFavoriteWithCurrentTrack()
        attachAudioEffects()
        publishPlaybackState()
        updateMediaButtonPreferences()
    }

    fun restorePlayback(
        songs: List<Song>,
        songId: Long,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatOneEnabled: Boolean
    ): Boolean {
        if (player.currentMediaItem != null || songs.isEmpty()) return false
        val restoredQueue = songs.toList()
        val startIndex = restoredQueue.indexOfFirst { it.id == songId }
        if (startIndex < 0) return false

        queue = restoredQueue
        player.shuffleModeEnabled = shuffleEnabled
        player.repeatMode = if (repeatOneEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.setMediaItems(restoredQueue.map(::toMediaItem), startIndex, positionMs.coerceAtLeast(0L))
        player.prepare()
        player.pause()
        syncFavoriteWithCurrentTrack()
        attachAudioEffects()
        publishPlaybackState()
        updateMediaButtonPreferences()
        return true
    }

    fun play() {
        if (player.currentMediaItem == null) return
        startServiceIfNecessary()
        player.play()
    }

    fun pause() {
        player.pause()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun skipToNext() {
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    fun skipToPrevious() {
        if (player.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    fun restorePlaybackModes(shuffleEnabled: Boolean, repeatOneEnabled: Boolean) {
        if (player.currentMediaItem != null) return
        player.shuffleModeEnabled = shuffleEnabled
        player.repeatMode = if (repeatOneEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        publishPlaybackState()
        updateMediaButtonPreferences()
    }

    fun setShuffleEnabled(enabled: Boolean) {
        if (player.shuffleModeEnabled == enabled) return
        player.shuffleModeEnabled = enabled
        publishPlaybackState()
        updateMediaButtonPreferences()
    }

    fun setRepeatOneEnabled(enabled: Boolean) {
        player.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        publishPlaybackState()
        updateMediaButtonPreferences()
    }

    fun refreshPlaybackState() {
        publishPlaybackState()
    }

    // ==========================================
    // Favorites Management
    // ==========================================

    fun setCurrentSongFavorite(songId: Long, isFavorite: Boolean) {
        val updatedIds = if (isFavorite) favoriteSongIds + songId else favoriteSongIds - songId
        if (currentFavoriteSongId == songId &&
            isCurrentSongFavorite == isFavorite &&
            favoriteSongIds == updatedIds
        ) {
            return
        }
        favoriteSongIds = updatedIds
        currentFavoriteSongId = songId
        isCurrentSongFavorite = isFavorite
        updateMediaButtonPreferences()
        publishPlaybackState()
    }

    private fun observeFavorites() {
        serviceScope.launch {
            songDao.getFavoriteSongIds().collect { ids ->
                favoriteSongIds = ids.toSet()
                if (syncFavoriteWithCurrentTrack()) {
                    updateMediaButtonPreferences()
                    publishPlaybackState()
                }
            }
        }
    }

    private fun syncFavoriteWithCurrentTrack(): Boolean {
        val songId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val favorite = songId != null && songId in favoriteSongIds
        val changed = currentFavoriteSongId != songId || isCurrentSongFavorite != favorite
        currentFavoriteSongId = songId
        isCurrentSongFavorite = favorite
        return changed
    }

    fun toggleCurrentFavorite() {
        val song = currentQueueSong() ?: return
        setCurrentSongFavorite(song.id, song.id !in favoriteSongIds)
        val nowFavorite = isCurrentSongFavorite
        serviceScope.launch {
            if (nowFavorite) {
                songDao.insertFavorite(
                    FavoriteSongEntity(
                        songId = song.id,
                        title = song.title,
                        artist = song.artist,
                        data = song.data,
                        albumArtUri = song.albumArtUri
                    )
                )
            } else {
                songDao.deleteFavorite(song.id)
            }
        }
    }

    // ==========================================
    // Audio Effects
    // ==========================================

    fun getAudioEffectsManager(): AudioEffectsManager? {
        attachAudioEffects()
        return audioEffectsManager
    }

    private fun attachAudioEffects() {
        if (!::player.isInitialized) return
        val sessionId = player.audioSessionId
        if (sessionId <= 0 || sessionId == effectsSessionId) return
        audioEffectsManager?.release()
        audioEffectsManager = AudioEffectsManager(sessionId)
        effectsSessionId = sessionId
    }

    // ==========================================
    // State Publishing & Helpers
    // ==========================================

    private fun currentQueueSong(): Song? {
        val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return null
        return queue.firstOrNull { it.id == mediaId }
    }

    private fun mediaButtonPreferences(): List<CommandButton> = listOf(
        CommandButton.Builder(CommandButton.ICON_PREVIOUS)
            .setDisplayName("Previous")
            .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .setSlots(CommandButton.SLOT_BACK)
            .build(),
        CommandButton.Builder(
            if (player.isPlaying) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY
        )
            .setDisplayName(if (player.isPlaying) "Pause" else "Play")
            .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
            .setSlots(CommandButton.SLOT_CENTRAL)
            .build(),
        CommandButton.Builder(CommandButton.ICON_NEXT)
            .setDisplayName("Next")
            .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .setSlots(CommandButton.SLOT_FORWARD)
            .build()
    )

    private fun updateMediaButtonPreferences() {
        mediaSession?.setMediaButtonPreferences(mediaButtonPreferences())
    }

    private fun toMediaItem(song: Song): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .apply { song.albumArtUri?.let { setArtworkUri(it.toUri()) } }
            .build()
        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.data.toUri())
            .setMediaMetadata(metadata)
            .build()
    }

    private fun scheduleProgressUpdates() {
        progressHandler.removeCallbacks(progressUpdater)
        progressHandler.postDelayed(progressUpdater, PROGRESS_UPDATE_MS)
    }

    private fun publishPlaybackState() {
        val currentSong = currentQueueSong()
        val duration = player.duration.takeUnless { it == C.TIME_UNSET } ?: 0L
        onPlaybackStateChanged?.invoke(
            MusicControllerUiState(
                playerState = when {
                    player.isPlaying -> PlayerState.PLAYING
                    player.playbackState == Player.STATE_IDLE -> PlayerState.STOPPED
                    else -> PlayerState.PAUSED
                },
                currentSong = currentSong,
                currentPosition = player.currentPosition.coerceAtLeast(0L),
                totalDuration = duration.coerceAtLeast(0L),
                isShuffleEnabled = player.shuffleModeEnabled,
                isRepeatOneEnabled = player.repeatMode == Player.REPEAT_MODE_ONE,
                isFavorite = currentSong != null && isCurrentSongFavorite
            )
        )
    }

    companion object {
        const val ACTION_LOCAL_BIND = "com.pro.neurotune.action.LOCAL_BIND"
        private const val ACTION_TOGGLE_FAVORITE = "com.pro.neurotune.action.TOGGLE_FAVORITE"
        const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
        private const val PROGRESS_UPDATE_MS = 500L
        private const val PLAYBACK_NOTIFICATION_CHANNEL_ID = "neurotune_playback"
    }
}
