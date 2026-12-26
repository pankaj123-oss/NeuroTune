package com.pro.neurotune.domain.Model

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val data: String,
    val albumArtUri: String? = null,
    val album: String = ""
)
