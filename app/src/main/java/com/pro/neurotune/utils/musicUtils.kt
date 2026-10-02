package com.pro.neurotune.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.pro.neurotune.service.MusicService

object musicUtils {
        fun sendMusicAction(
            context: Context,
            action: String,
            songUri: String? = null
        ) {
            val intent = Intent(context, MusicService::class.java).apply {
                this.action = action
                songUri?.let { putExtra("song_uri", it) }
            }
            ContextCompat.startForegroundService(context, intent)
        }
}