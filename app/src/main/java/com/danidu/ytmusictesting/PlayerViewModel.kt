package com.danidu.ytmusictesting

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** One horizontal row on the Home screen, filled by a YT Music song search. */
data class Shelf(
    val title: String,
    val subtitle: String?,
    val query: String,
    val songs: List<Song> = emptyList(),
    val loading: Boolean = true,
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    // ---- home state ----
    // Edit this list to change what the Home screen shows.
    val shelves = mutableStateListOf(
        Shelf("Top picks for you", null, "Sinhala hits 2026"),
        Shelf("Indian Music", null, "Bollywood hits 2026"),
        Shelf("Tamil Hits", null, "Tamil hits 2026"),
        Shelf("New releases", null, "new songs 2026"),
        Shelf("All hits", null, "Pop hits 2026"),
        Shelf("Fresh drops", "LATEST HITS, SERVED HOT!", "latest hits this week"),
        Shelf("Ghazal & Sufi Essentials", null, "Ghazal Sufi songs"),
        Shelf("This year in music", "THE HITS OF 2026", "Hits of 2026"),
    )

    val recent = mutableStateListOf<Song>()

    // ---- search state ----
    var query by mutableStateOf("")

    var results by mutableStateOf<List<Song>>(emptyList())
        private set

    var searching by mutableStateOf(false)
        private set

    var searchError by mutableStateOf<String?>(null)
        private set

    // ---- player state ----
    var currentTitle by mutableStateOf<String?>(null)
        private set

    var currentArtist by mutableStateOf<String?>(null)
        private set

    var currentArtwork by mutableStateOf<String?>(null)
        private set

    var playing by mutableStateOf(false)
        private set

    var buffering by mutableStateOf(false)
        private set

    var positionMs by mutableStateOf(0L)
        private set

    var durationMs by mutableStateOf(0L)
        private set

    var hasNext by mutableStateOf(false)
        private set

    var hasPrevious by mutableStateOf(false)
        private set

    var playerError by mutableStateOf<String?>(null)
        private set

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing = isPlaying
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            buffering = playbackState == Player.STATE_BUFFERING
            controller?.let { sync(it) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            playerError = null
            controller?.let { sync(it) }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            controller?.let { sync(it) }
        }

        override fun onPlayerError(error: PlaybackException) {
            playerError = error.cause?.message ?: error.message ?: error.errorCodeName
        }
    }

    init {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                playing = c.isPlaying
                sync(c)
            } catch (e: Exception) {
                playerError = "Couldn't connect to the player: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(context))

        loadHome()

        // progress ticker
        viewModelScope.launch {
            while (isActive) {
                controller?.let { c ->
                    if (c.mediaItemCount > 0) {
                        positionMs = c.currentPosition
                        durationMs = if (c.duration == C.TIME_UNSET) 0L else c.duration
                    }
                }
                delay(400)
            }
        }
    }

    private fun sync(c: MediaController) {
        val md = c.mediaMetadata
        currentTitle = md.title?.toString()
        currentArtist = md.artist?.toString()
        currentArtwork = md.artworkUri?.toString()
        hasNext = c.hasNextMediaItem()
        hasPrevious = c.hasPreviousMediaItem()
        durationMs = if (c.duration == C.TIME_UNSET) 0L else c.duration
    }

    fun loadHome() {
        for (i in shelves.indices) {
            val query = shelves[i].query
            viewModelScope.launch {
                val songs = try {
                    YtMusicSource.search(query).take(15)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptyList()
                }
                shelves[i] = shelves[i].copy(songs = songs, loading = false)
            }
        }
    }

    fun search() {
        val q = query.trim()
        if (q.isEmpty()) return
        viewModelScope.launch {
            searching = true
            searchError = null
            try {
                val found = YtMusicSource.search(q)
                results = found
                if (found.isEmpty()) searchError = "No songs found"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                searchError = e.message ?: e.javaClass.simpleName
            } finally {
                searching = false
            }
        }
    }

    fun playSongs(songs: List<Song>, index: Int) {
        val c = controller ?: return
        playerError = null
        songs.getOrNull(index)?.let { played ->
            recent.removeAll { it.id == played.id }
            recent.add(0, played)
            if (recent.size > 20) recent.removeAt(recent.lastIndex)
        }
        c.setMediaItems(songs.map { it.toMediaItem() }, index, 0L)
        c.prepare()
        c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
