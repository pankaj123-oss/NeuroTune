package com.pro.neurotune.data.datasource

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import com.pro.neurotune.domain.Model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject


class MediaStoreDataSource @Inject constructor(
    @ApplicationContext private val context: Context
){
    fun getAllSongs():List<Song>{
        val contentResolver = context.contentResolver
        val songList = mutableListOf<Song>()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ALBUM
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC}!= 0"
        val selectOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val cursor = contentResolver.query(collection,projection,selection,null,selectOrder)

        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)

            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val title = it.getString(titleColumn)?.takeIf(String::isNotBlank) ?: "Unknown title"
                val artist = it.getString(artistColumn)?.takeIf(String::isNotBlank) ?: "Unknown artist"
                val albumId = it.getLong(albumIdColumn)
                val album = it.getString(albumColumn).orEmpty()
                val contentUri = ContentUris.withAppendedId(collection, id)

                val albumArtUri = ContentUris.withAppendedId(
                    "content://media/external/audio/albumart".toUri(),
                    albumId
                )

                songList.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        data = contentUri.toString(),
                        albumArtUri = albumArtUri.toString(),
                        album = album
                    )
                )
            }
        }

        return songList
    }
}
