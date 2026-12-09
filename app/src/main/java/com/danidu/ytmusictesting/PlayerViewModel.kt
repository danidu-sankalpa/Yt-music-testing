package com.danidu.ytmusictesting

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One horizontal row on the Home screen, filled by a YT Music song search. */
data class Shelf(
    val title: String,
    val subtitle: String?,
    val query: String,
    val songs: List<Song> = emptyList(),
    val loading: Boolean = true,
)

private val DefaultAccent = Color(0xFF0E4D45)

data class PlaylistInfo(val id: Long, val name: String, val songs: List<Song>)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var accentJob: Job? = null
    private var sleepJob: Job? = null
    private var lyricsJob: Job? = null
    private var lyricsFor: String? = null
    private val lyricsCache = HashMap<String, Lyrics?>()

    // ---- home ----
    // Edit this list to change what the Home screen shows.
    val shelves = mutableStateListOf(
        Shelf("Top picks for you", null, "Sinhala hits 2026"),
        Shelf("Indian Music", null, "Bollywood hits 2026"),
        Shelf("Tamil Hits", null, "Tamil hits 2026"),
        Shelf("New releases", null, "new songs 2026"),
        Shelf("All hits", null, "Pop hits 2026"),
        Shelf("Fresh drops", "LATEST HITS, SERVED HOT", "latest hits this week"),
        Shelf("Ghazal & Sufi", null, "Ghazal Sufi songs"),
        Shelf("This year in music", "THE HITS OF 2026", "Hits of 2026"),
    )

    // ---- saved data (Room) ----
    var recent by mutableStateOf<List<Song>>(emptyList())
        private set

    var history by mutableStateOf<List<Song>>(emptyList())
        private set

    var likedSongs by mutableStateOf<List<Song>>(emptyList())
        private set

    var likedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    var playlists by mutableStateOf<List<PlaylistInfo>>(emptyList())
        private set

    var recentSearches by mutableStateOf<List<String>>(emptyList())
        private set

    // ---- search ----
    var query by mutableStateOf("")

    var results by mutableStateOf<List<Song>>(emptyList())
        private set

    var searching by mutableStateOf(false)
        private set

    var searchError by mutableStateOf<String?>(null)
        private set

    // ---- player ----
    var currentId by mutableStateOf<String?>(null)
        private set

    var currentTitle by mutableStateOf<String?>(null)
        private set

    var currentArtist by mutableStateOf<String?>(null)
        private set

    var currentArtwork by mutableStateOf<String?>(null)
        private set

    var accent by mutableStateOf(DefaultAccent)
        private set

    /** Three colours from the artwork; the Now Playing background drifts between them. */
    var accents by mutableStateOf(List(3) { DefaultAccent })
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

    var shuffle by mutableStateOf(false)
        private set

    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF)
        private set

    var queue by mutableStateOf<List<Song>>(emptyList())
        private set

    var queueIndex by mutableStateOf(0)
        private set

    var audioInfo by mutableStateOf<String?>(null)
        private set

    var playerError by mutableStateOf<String?>(null)
        private set

    var lyrics by mutableStateOf<Lyrics?>(null)
        private set

    var lyricsLoading by mutableStateOf(false)
        private set

    var sleepEndsAt by mutableStateOf<Long?>(null)
        private set

    var sleepRemainingMs by mutableStateOf<Long?>(null)
        private set

    val currentSong: Song?
        get() = currentId?.let {
            Song(it, currentTitle ?: "", currentArtist ?: "", currentArtwork, durationMs / 1000)
        }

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
            mediaItem?.let { logPlay(it.toSong()) }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            controller?.let { sync(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            controller?.let { sync(it) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            controller?.let { sync(it) }
        }

        override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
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

        viewModelScope.launch {
            dao.recent(20).collect { rows -> recent = rows.map { it.toSong() } }
        }
        viewModelScope.launch {
            dao.fullHistory(200).collect { rows -> history = rows.map { it.toSong() } }
        }
        viewModelScope.launch {
            dao.liked().collect { rows ->
                likedSongs = rows.map { it.toSong() }
                likedIds = rows.map { it.songId }.toSet()
            }
        }

        viewModelScope.launch {
            dao.searches().collect { rows -> recentSearches = rows.map { it.query } }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(dao.playlists(), dao.playlistSongs()) { lists, songs ->
                lists.map { pl ->
                    PlaylistInfo(pl.id, pl.name, songs.filter { it.playlistId == pl.id }.map { it.toSong() })
                }
            }.collect { playlists = it }
        }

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
                audioInfo = currentId?.let { YtMusicSource.audioLabel(it) }
                sleepRemainingMs = sleepEndsAt?.let {
                    ((it - System.currentTimeMillis()).coerceAtLeast(0L) / 1000) * 1000
                }
                delay(400)
            }
        }
    }

    private fun sync(c: MediaController) {
        val md = c.mediaMetadata
        currentId = c.currentMediaItem?.mediaId
        currentTitle = md.title?.toString()
        currentArtist = md.artist?.toString()

        val art = md.artworkUri?.toString()
        if (art != currentArtwork) {
            currentArtwork = art
            updateAccent(art)
        }

        hasNext = c.hasNextMediaItem()
        hasPrevious = c.hasPreviousMediaItem()
        shuffle = c.shuffleModeEnabled
        repeatMode = c.repeatMode
        queueIndex = c.currentMediaItemIndex
        queue = List(c.mediaItemCount) { c.getMediaItemAt(it).toSong() }
        durationMs = if (c.duration == C.TIME_UNSET) 0L else c.duration

        if (currentId != lyricsFor) loadLyrics(c.currentMediaItem?.toSong())
    }

    private fun loadLyrics(song: Song?) {
        lyricsJob?.cancel()
        lyricsFor = song?.id
        lyrics = null
        if (song == null) {
            lyricsLoading = false
            return
        }
        if (lyricsCache.containsKey(song.id)) {
            lyrics = lyricsCache[song.id]
            lyricsLoading = false
            return
        }
        lyricsLoading = true
        lyricsJob = viewModelScope.launch {
            delay(400) // skip the request when the user is skipping through songs quickly
            val found = LrcLibSource.fetch(song.title, song.artist, song.durationSec)
            lyricsCache[song.id] = found
            lyrics = found
            lyricsLoading = false
        }
    }

    /** Picks a colour from the artwork; every screen tints itself with it. */
    private fun updateAccent(url: String?) {
        accentJob?.cancel()
        if (url == null) {
            accent = DefaultAccent
            accents = List(3) { DefaultAccent }
            return
        }
        accentJob = viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable?.toBitmap() ?: return@launch
                val rgbs = withContext(Dispatchers.Default) {
                    val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                    val first = palette.vibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
                    val second = palette.darkVibrantSwatch ?: palette.mutedSwatch ?: first
                    val third = palette.mutedSwatch ?: palette.dominantSwatch ?: first
                    listOfNotNull(first?.rgb, second?.rgb, third?.rgb)
                }
                if (rgbs.size < 3) return@launch
                accent = lerp(Color(rgbs[0]), Color.Black, 0.45f)
                accents = rgbs.map { lerp(Color(it), Color.Black, 0.3f) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // keep the old accent
            }
        }
    }

    private fun logPlay(song: Song) {
        if (song.id.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertHistory(
                HistoryEntry(
                    songId = song.id,
                    title = song.title,
                    artist = song.artist,
                    thumbnailUrl = song.thumbnailUrl,
                    durationSec = song.durationSec,
                    playedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    // ---- home / search ----

    fun loadHome() {
        for (i in shelves.indices) {
            val shelfQuery = shelves[i].query
            viewModelScope.launch {
                val songs = try {
                    YtMusicSource.search(shelfQuery).take(15)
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
        viewModelScope.launch(Dispatchers.IO) { dao.insertSearch(SearchEntry(q, System.currentTimeMillis())) }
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

    fun searchFor(text: String) {
        query = text
        search()
    }

    fun deleteSearch(text: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteSearch(text) }
    }

    fun clearSearches() {
        viewModelScope.launch(Dispatchers.IO) { dao.clearSearches() }
    }

    // ---- playlists ----

    fun createPlaylist(name: String, firstSong: Song? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val id = dao.insertPlaylist(PlaylistEntity(name = clean, createdAt = System.currentTimeMillis()))
            firstSong?.let { dao.addToPlaylist(it.toPlaylistEntry(id)) }
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deletePlaylistSongs(id)
            dao.deletePlaylist(id)
        }
    }

    fun addToPlaylist(id: Long, song: Song) {
        viewModelScope.launch(Dispatchers.IO) { dao.addToPlaylist(song.toPlaylistEntry(id)) }
    }

    fun removeFromPlaylist(id: Long, song: Song) {
        viewModelScope.launch(Dispatchers.IO) { dao.removeFromPlaylist(id, song.id) }
    }

    private fun Song.toPlaylistEntry(playlistId: Long) = PlaylistSongEntry(
        playlistId = playlistId,
        songId = id,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
        durationSec = durationSec,
        addedAt = System.currentTimeMillis(),
    )

    // ---- playback ----

    fun playSongs(songs: List<Song>, index: Int) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        playerError = null
        c.setMediaItems(songs.map { it.toMediaItem() }, index.coerceIn(0, songs.lastIndex), 0L)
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

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    // ---- queue ----

    fun playNext(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        c.addMediaItem(c.currentMediaItemIndex + 1, song.toMediaItem())
    }

    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        c.addMediaItem(song.toMediaItem())
    }

    fun removeFromQueue(index: Int) {
        controller?.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
            c.moveMediaItem(from, to)
        }
    }

    fun skipTo(index: Int) {
        val c = controller ?: return
        c.seekTo(index, C.TIME_UNSET)
        c.play()
    }

    // ---- likes ----

    fun toggleLike(song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            if (song.id in likedIds) {
                dao.unlike(song.id)
            } else {
                dao.like(
                    LikedEntry(
                        songId = song.id,
                        title = song.title,
                        artist = song.artist,
                        thumbnailUrl = song.thumbnailUrl,
                        durationSec = song.durationSec,
                        likedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    // ---- sleep timer ----

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null) {
            sleepEndsAt = null
            sleepRemainingMs = null
            return
        }
        val millis = minutes * 60_000L
        sleepEndsAt = System.currentTimeMillis() + millis
        sleepJob = viewModelScope.launch {
            delay(millis)
            controller?.pause()
            sleepEndsAt = null
            sleepRemainingMs = null
        }
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
