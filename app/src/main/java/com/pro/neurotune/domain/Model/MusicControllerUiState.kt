package com.pro.neurotune.domain.Model

enum class PlayerState {
    PLAYING,
    PAUSED,
    STOPPED
}

data class MusicControllerUiState(
    val playerState: PlayerState? = null,
    val currentSong: Song? = null,
    val currentPosition: Long = 0L,
    val totalDuration: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val isRepeatOneEnabled: Boolean = false,
    val isFavorite: Boolean = false
)
