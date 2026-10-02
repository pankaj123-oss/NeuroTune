package com.pro.neurotune.ui.views

import android.app.Application
import android.content.ContentUris
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pro.neurotune.domain.Model.MusicControllerUiState
import com.pro.neurotune.domain.Model.Song
import com.pro.neurotune.ui.views.song_screen.PlayerState
import com.pro.neurotune.utils.state.ErrorType
import com.pro.neurotune.utils.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import androidx.core.net.toUri
import com.pro.neurotune.domain.repository.MusicRepository
import com.pro.neurotune.utils.musicUtils.sendMusicAction
import kotlinx.coroutines.delay


sealed class SongEvent {
    object PauseSong : SongEvent()
    object ResumeSong : SongEvent()
    object SkipToNextSong : SongEvent()
    object SkipToPreviousSong : SongEvent()
    data class SeekSongToPosition(val position: Long) : SongEvent()
}

@HiltViewModel
class NeuroTuneViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    application: Application
) : AndroidViewModel(application) {
    private val _songs = mutableStateListOf<Song>()

    var musicControllerUiState by mutableStateOf(MusicControllerUiState())
        private set

    fun updateMusicControllerState(newState: MusicControllerUiState) {
        musicControllerUiState = newState
    }

    var uiState: UiState<List<Song>> by mutableStateOf(UiState.Loading)
        private set

    val permissionGranted = mutableStateOf(false)

    fun loadSongs() {
        viewModelScope.launch {
            _songs.clear()
            _songs.addAll(musicRepository.getLocalSongs())

                uiState = if (_songs.isEmpty()) {
                    UiState.Error(message = "No songs found", type = ErrorType.NO_DATA)
                } else {
                    UiState.Success(_songs)
                }
        }
    }

    fun startProgressUpdates(
        getPosition: () -> Long,
        getDuration: () -> Long,
        isPlaying: () -> Boolean
    ) {
        viewModelScope.launch {
            while (true) {
                if (isPlaying()) {
                    musicControllerUiState = musicControllerUiState.copy(
                        currentPosition = getPosition(),
                        totalDuration = getDuration()
                    )
                }
                delay(500)
            }
        }
    }

}
