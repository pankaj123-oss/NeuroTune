package com.pro.neurotune.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.pro.neurotune.service.MusicService

object musicUtils {
    fun sendMusicAction(
        context: Context,
        action: String,
        songUri: String? = null,
        songTitle: String? = null,
        songArtist: String? = null,
        songAlbumArtUri: String? = null
    ) {
        val intent = Intent(context, MusicService::class.java).apply {
            this.action = action
            songUri?.let { putExtra("song_uri", it) }
            songTitle?.let { putExtra("song_title", it) }
            songArtist?.let { putExtra("song_artist", it) }
            songAlbumArtUri?.let { putExtra("song_album_art", it) }
        }
        ContextCompat.startForegroundService(context, intent)
    }
}
