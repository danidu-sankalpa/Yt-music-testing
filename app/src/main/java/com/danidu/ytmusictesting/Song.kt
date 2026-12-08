package com.danidu.ytmusictesting

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationSec: Long,
)

/** Controller-side item: only id + metadata. The service adds the real URI. */
fun Song.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setArtworkUri(thumbnailUrl?.let { Uri.parse(it) })
                .build()
        )
        .build()

fun formatTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}
