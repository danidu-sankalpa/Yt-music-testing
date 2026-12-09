package com.danidu.ytmusictesting

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** One lyric line. timeMs is -1 when the lyrics have no timing (plain text). */
data class LyricLine(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricLine>, val synced: Boolean)

/** Lyrics from LRCLIB (https://lrclib.net), a free community lyrics database. */
object LrcLibSource {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val timeTag = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    suspend fun fetch(title: String, artist: String, durationSec: Long): Lyrics? =
        withContext(Dispatchers.IO) {
            try {
                val cleanTitle = cleanTitle(title)
                val mainArtist = mainArtist(artist)

                // 1) exact lookup
                val exactUrl = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
                    .addQueryParameter("track_name", cleanTitle)
                    .addQueryParameter("artist_name", mainArtist)
                    .apply { if (durationSec > 0) addQueryParameter("duration", durationSec.toString()) }
                    .build()
                get(exactUrl.toString())?.let { body ->
                    toLyrics(JSONObject(body))?.let { return@withContext it }
                }

                // 2) fuzzy search, prefer a result that has timing
                val searchUrl = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                    .addQueryParameter("track_name", cleanTitle)
                    .addQueryParameter("artist_name", mainArtist)
                    .build()
                val results = get(searchUrl.toString())?.let { JSONArray(it) } ?: return@withContext null
                val candidates = (0 until results.length()).map { results.getJSONObject(it) }
                val synced = candidates.firstOrNull { it.text("syncedLyrics").isNotBlank() }
                (synced ?: candidates.firstOrNull { it.text("plainLyrics").isNotBlank() })
                    ?.let { toLyrics(it) }
            } catch (e: Exception) {
                null
            }
        }

    private fun get(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "YtMusicTesting/0.1 (personal test app)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key, "")

    private fun toLyrics(obj: JSONObject): Lyrics? {
        val syncedText = obj.text("syncedLyrics")
        if (syncedText.isNotBlank()) {
            val lines = parseLrc(syncedText)
            if (lines.isNotEmpty()) return Lyrics(lines, synced = true)
        }
        val plain = obj.text("plainLyrics")
        if (plain.isNotBlank()) {
            return Lyrics(plain.lines().map { LyricLine(-1L, it.trim()) }, synced = false)
        }
        return null
    }

    private fun parseLrc(text: String): List<LyricLine> {
        val out = mutableListOf<LyricLine>()
        for (raw in text.lines()) {
            val tags = timeTag.findAll(raw).toList()
            if (tags.isEmpty()) continue
            val content = raw.substring(tags.last().range.last + 1).trim()
            for (tag in tags) {
                val minutes = tag.groupValues[1].toLong()
                val seconds = tag.groupValues[2].toLong()
                val fraction = tag.groupValues[3]
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    else -> fraction.take(3).toLong()
                }
                out += LyricLine((minutes * 60 + seconds) * 1000 + millis, content)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** "Song (feat. X) | Official" -> "Song" */
    private fun cleanTitle(title: String): String =
        title.substringBefore('|')
            .replace(Regex("""\(.*?\)|\[.*?]"""), "")
            .trim()
            .ifEmpty { title }

    /** "A, B & C" -> "A" */
    private fun mainArtist(artist: String): String =
        artist.split(',', '&').first().trim()
}
