package com.sleek.music

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Letras sincronizadas desde LRCLIB (https://lrclib.net), API gratuita y abierta. */
object LrcLib {

    private val lineRegex = Regex("""\[(\d+):(\d+)(?:[.:](\d+))?](.*)""")

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun fetch(song: Song): Lyrics? {
        return try {
            val url = URL(
                "https://lrclib.net/api/get?artist_name=${enc(song.artist)}" +
                    "&track_name=${enc(song.title)}&album_name=${enc(song.album)}" +
                    "&duration=${song.durationMs / 1000}"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "SleekMusic/1.0")
            }
            if (conn.responseCode != 200) return null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val synced = if (json.isNull("syncedLyrics")) null else json.getString("syncedLyrics")
            val plain = if (json.isNull("plainLyrics")) null else json.getString("plainLyrics")
            val lines = synced?.let { parse(it) } ?: emptyList()
            if (lines.isEmpty() && plain.isNullOrBlank()) null else Lyrics(lines, plain)
        } catch (e: Exception) {
            null
        }
    }

    private fun parse(lrc: String): List<LyricLine> =
        lrc.lines().mapNotNull { raw ->
            val m = lineRegex.matchEntire(raw.trim()) ?: return@mapNotNull null
            val min = m.groupValues[1].toLong()
            val sec = m.groupValues[2].toLong()
            val fracStr = m.groupValues[3]
            val ms = when {
                fracStr.isEmpty() -> 0L
                fracStr.length == 2 -> fracStr.toLong() * 10
                else -> fracStr.take(3).toLong()
            }
            LyricLine(min * 60_000 + sec * 1000 + ms, m.groupValues[4].trim())
        }.sortedBy { it.timeMs }
}
