package com.danidu.ytmusictesting

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Gets songs and audio stream URLs from YT Music through NewPipe Extractor.
 * This is unofficial and can break whenever YouTube changes something.
 */
object YtMusicSource {

    private const val CACHE_TTL_MS = 4L * 60 * 60 * 1000 // stream URLs expire after a few hours

    private class CachedUrl(val url: String, val time: Long)

    private val streamCache = ConcurrentHashMap<String, CachedUrl>()
    private val audioLabels = ConcurrentHashMap<String, String>()

    /** e.g. "WEBM · 160 kbps", known once a song's stream has been resolved. */
    fun audioLabel(videoId: String): String? = audioLabels[videoId]
    private var initialized = false

    @Synchronized
    fun init() {
        if (initialized) return
        NewPipe.init(OkHttpDownloader(), Localization.fromLocale(Locale.US), ContentCountry("US"))
        initialized = true
    }

    suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        init()
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery(query, listOf("music_songs"), "")
        val extractor = service.getSearchExtractor(handler)
        extractor.fetchPage()

        extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .map { item ->
                Song(
                    id = videoId(item.url),
                    title = item.name,
                    artist = item.uploaderName ?: "",
                    thumbnailUrl = item.thumbnails.maxByOrNull { it.height }?.url,
                    durationSec = item.duration,
                )
            }
            .filter { it.id.isNotEmpty() }
    }

    /** Blocking. Called from the player's loading thread (and fine to call from any background thread). */
    fun streamUrl(videoId: String): String {
        init()
        val now = System.currentTimeMillis()
        streamCache[videoId]?.let { if (now - it.time < CACHE_TTL_MS) return it.url }

        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
        val candidates = info.audioStreams.filter {
            it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
        }
        val best = candidates.filter { it.format == MediaFormat.M4A }.maxByOrNull { it.averageBitrate }
            ?: candidates.maxByOrNull { it.averageBitrate }
            ?: throw IOException("No playable audio stream found")

        val url = best.content
        val format = best.format?.suffix?.uppercase() ?: "AUDIO"
        audioLabels[videoId] = if (best.averageBitrate > 0) "$format · ${best.averageBitrate} kbps" else format
        streamCache[videoId] = CachedUrl(url, now)
        return url
    }

    private fun videoId(url: String): String =
        Uri.parse(url).getQueryParameter("v") ?: url.substringAfterLast('/').substringBefore('?')
}
