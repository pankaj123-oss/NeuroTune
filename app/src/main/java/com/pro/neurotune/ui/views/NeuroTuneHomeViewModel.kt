package com.pro.neurotune.ui.views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.neurotune.data.local.dao.SongDao
import com.pro.neurotune.data.local.entity.FavoriteSongEntity
import com.pro.neurotune.data.local.entity.PlaylistEntity
import com.pro.neurotune.data.local.entity.PlaylistSongCrossRef
import com.pro.neurotune.data.local.preferences.LastPlayedState
import com.pro.neurotune.data.local.preferences.UserPreferencesRepository
import com.pro.neurotune.domain.Model.MusicControllerUiState
import com.pro.neurotune.domain.Model.PlayerState
import com.pro.neurotune.domain.Model.Song
import com.pro.neurotune.domain.repository.MusicRepository
import com.pro.neurotune.utils.state.ErrorType
import com.pro.neurotune.utils.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import javax.inject.Inject

enum class HomeTab {
    ALL,
    FAVORITES,
    PLAYLISTS
}

sealed class SongEvent {
    object PauseSong : SongEvent()
    object ResumeSong : SongEvent()
    object SkipToNextSong : SongEvent()
    object SkipToPreviousSong : SongEvent()
    data class SeekSongToPosition(val position: Long) : SongEvent()
    object ToggleShuffle : SongEvent()
    object ToggleRepeat : SongEvent()
}

@HiltViewModel
class NeuroTuneViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val songDao: SongDao,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs = _songs.asStateFlow()

    private val _favoriteSongIds = MutableStateFlow<Set<Long>>(emptySet())
    val favoriteSongIds = _favoriteSongIds.asStateFlow()
    private val _playlists = MutableStateFlow<List<PlaylistEntity>>(emptyList())
    val playlists = _playlists.asStateFlow()
    private val _selectedTab = MutableStateFlow(HomeTab.ALL)
    val selectedTab = _selectedTab.asStateFlow()

    private val _musicControllerUiState = MutableStateFlow(MusicControllerUiState())
    val musicControllerUiState = _musicControllerUiState.asStateFlow()
    private val _lastPlayedState = MutableStateFlow(LastPlayedState())
    val lastPlayedState = _lastPlayedState.asStateFlow()
    private var lastPersistedSongId = -1L
    private var lastPersistedPosition = 0L

    private val _uiState = MutableStateFlow<UiState<List<Song>>>(UiState.Loading)
    val uiState = _uiState.asStateFlow()
    private var loadSongsJob: Job? = null

    init {
        observeFavorites()
        observePlaylists()
        observePreferences()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            songDao.getFavoriteSongIds().collectLatest { _favoriteSongIds.value = it.toSet() }
        }
    }

    private fun observePlaylists() {
        viewModelScope.launch {
            songDao.getPlaylists().collectLatest {
                _playlists.value = it
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferencesRepository.lastPlayedState.collectLatest { preferences ->
                _lastPlayedState.value = preferences
                lastPersistedSongId = preferences.songId
                lastPersistedPosition = preferences.position
                _musicControllerUiState.value = _musicControllerUiState.value.copy(
                    isShuffleEnabled = preferences.isShuffle,
                    isRepeatOneEnabled = preferences.isRepeatOne
                )
            }
        }
    }

    fun acceptPlaybackState(state: MusicControllerUiState) {
        val previousState = _musicControllerUiState.value
        _musicControllerUiState.value = state
        state.currentSong?.let { song ->
            val songChanged = song.id != lastPersistedSongId
            val stopped = previousState.playerState == PlayerState.PLAYING &&
                    state.playerState != PlayerState.PLAYING
            val shouldSavePosition = songChanged || stopped ||
                    abs(state.currentPosition - lastPersistedPosition) >= 5_000L
            val modesChanged = previousState.isShuffleEnabled != state.isShuffleEnabled ||
                    previousState.isRepeatOneEnabled != state.isRepeatOneEnabled
            if (shouldSavePosition || modesChanged) {
                if (shouldSavePosition) {
                    lastPersistedSongId = song.id
                    lastPersistedPosition = state.currentPosition
                }
                viewModelScope.launch {
                    if (shouldSavePosition) {
                        userPreferencesRepository.saveLastPlayedSong(song.id, state.currentPosition)
                    }
                    if (modesChanged) {
                        userPreferencesRepository.savePlayerModes(
                            isShuffle = state.isShuffleEnabled,
                            isRepeatOne = state.isRepeatOneEnabled
                        )
                    }
                }
            }
        }
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            if (_favoriteSongIds.value.contains(song.id)) {
                songDao.deleteFavorite(song.id)
            } else {
                songDao.insertFavorite(
                    FavoriteSongEntity(
                        songId = song.id,
                        title = song.title,
                        artist = song.artist,
                        data = song.data,
                        albumArtUri = song.albumArtUri
                    )
                )
            }
        }
    }

    fun isFavorite(songId: Long): Boolean = _favoriteSongIds.value.contains(songId)

    fun selectTab(tab: HomeTab) {
        _selectedTab.value = tab
    }

    fun createPlaylist(name: String, initialSongId: Long? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val playlistId = songDao.insertPlaylist(PlaylistEntity(name = name.trim()))
            initialSongId?.let { songId ->
                songDao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, songId))
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            songDao.deletePlaylistAndSongs(playlistId)
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            songDao.addSongToPlaylist(PlaylistSongCrossRef(playlistId = playlistId, songId = songId))
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { songDao.removeSongFromPlaylist(playlistId, songId) }
    }

    fun playlistSongIds(playlistId: Long): Flow<List<Long>> =
        songDao.getSongIdsForPlaylist(playlistId)

    fun loadSongs() {
        if (loadSongsJob?.isActive == true) return
        loadSongsJob = viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val songs = musicRepository.getLocalSongs()
                _songs.value = songs
                _uiState.value = if (songs.isEmpty()) {
                    UiState.Error(message = "No songs found", type = ErrorType.NO_DATA)
                } else {
                    UiState.Success(songs)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: SecurityException) {
                _uiState.value = UiState.Error(
                    message = "Audio library permission is required to load songs",
                    type = ErrorType.UNKNOWN
                )
            } catch (error: Exception) {
                _uiState.value = UiState.Error(
                    message = error.localizedMessage ?: "Unable to load songs",
                    type = ErrorType.UNKNOWN
                )
            }
        }
    }
}
