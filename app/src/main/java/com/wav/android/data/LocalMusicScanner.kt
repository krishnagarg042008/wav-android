package com.wav.android.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LocalMusicScanner {

    fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun hasAudioPermission(ctx: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            ctx,
            requiredAudioPermission()
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun scanDeviceMusic(ctx: Context): List<Track> = withContext(Dispatchers.IO) {
        if (!hasAudioPermission(ctx)) return@withContext emptyList()

        val tracks = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 15000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        runCatching {
            ctx.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.trim().orEmpty()
                    if (title.isBlank()) continue

                    val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "Local Track" else rawArtist
                    val album = cursor.getString(albumCol)?.trim().orEmpty().takeUnless { it == "<unknown>" }.orEmpty()
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                    val mime = cursor.getString(mimeCol)?.lowercase().orEmpty()
                    val displayName = cursor.getString(nameCol)?.lowercase().orEmpty()

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBase, albumId).toString()
                    } else ""

                    val badge = detectFormatBadge(displayName, mime)
                    val totalSec = durationMs / 1000L
                    val durText = "%d:%02d".format(totalSec / 60L, totalSec % 60L)

                    tracks.add(
                        Track(
                            id = "local_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            durationText = durText,
                            thumbnailUrl = artUri,
                            isLocal = true,
                            localUri = contentUri,
                            formatBadge = badge
                        )
                    )
                }
            }
        }
        tracks
    }

    private fun detectFormatBadge(displayName: String, mime: String): String {
        return when {
            displayName.endsWith(".flac") || mime.contains("flac") -> "FLAC"
            displayName.endsWith(".wav") || mime.contains("wav") -> "WAV"
            displayName.endsWith(".alac") || mime.contains("alac") -> "ALAC"
            displayName.endsWith(".opus") || mime.contains("opus") -> "OPUS"
            displayName.endsWith(".m4a") || displayName.endsWith(".aac") || mime.contains("mp4") || mime.contains("aac") -> "M4A"
            displayName.endsWith(".ogg") || mime.contains("ogg") -> "OGG"
            displayName.endsWith(".mp3") || mime.contains("mpeg") -> "MP3"
            else -> "AUDIO"
        }
    }
}
