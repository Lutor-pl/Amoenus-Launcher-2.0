// Amoenus Launcher
// Copyright © 2026 Lutor (https://github.com/Lutor-pl)

package app.amoenus.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Eine Mediathek (Ordner) auf dem Plex-Server, z. B. „Serien“ oder „Filme UHD“. */
data class PlexSection(val key: String, val title: String, val type: String) {
    val isShows get() = type == "show"
    /** Plex-Typnummer für Abfragen: 1 = Film, 2 = Serie. */
    val itemType get() = if (isShows) 2 else 1
}

/** Eine Reihe auf einer Seite (Weiterschauen, Zuletzt hinzugefügt …). */
data class PlexHub(val id: String, val title: String, val items: List<PlexMediaItem>)

data class PlexGenre(val key: String, val title: String)

/** Eine Ton- oder Untertitelspur laut Plex. */
data class PlexStream(
    val id: Long,
    val type: Int,                // 1 Bild, 2 Ton, 3 Untertitel
    val codec: String?,
    val language: String?,        // Anzeigename („Deutsch“)
    val languageCode: String?,    // „ger“
    val title: String?,
    val channels: Int?,
    val selected: Boolean,
    val default: Boolean,
    val forced: Boolean,
    val external: Boolean,
    val displayTitle: String?,
    val extendedDisplayTitle: String?,
    val bitDepth: Int?,
    val profile: String?,
    val colorTrc: String?,
    val dovi: Boolean,
    val doviProfile: Int?,
    val width: Int?,
    val height: Int?,
    val frameRate: Double?,
)

/** Technik einer Datei: Bild, Ton, Untertitel, Größe. */
data class PlexMediaInfo(
    val container: String?,
    val videoCodec: String?,
    val videoResolution: String?,
    val width: Int?,
    val height: Int?,
    val aspectRatio: Double?,
    val bitrate: Int?,
    val size: Long?,
    val videoStream: PlexStream?,
    val audio: List<PlexStream>,
    val subtitles: List<PlexStream>,
) {
    val hdr: String? get() {
        val v = videoStream ?: return null
        return when {
            v.dovi -> "Dolby Vision"
            v.colorTrc == "smpte2084" -> "HDR10"
            v.colorTrc == "arib-std-b67" -> "HLG"
            else -> null
        }
    }

    /** „4K“, „1080p“, „720p“, „SD“. */
    val resolutionLabel: String? get() {
        val h = height ?: 0; val w = width ?: 0
        return when {
            w >= 3200 || h >= 1800 -> "4K"
            w >= 1800 || h >= 1000 -> "1080p"
            w >= 1200 || h >= 700 -> "720p"
            w > 0 || h > 0 -> "SD"
            else -> videoResolution?.let { r -> when (r.lowercase()) { "4k" -> "4K"; "1080", "720" -> "${r}p"; "sd", "480", "576" -> "SD"; else -> r } }
        }
    }
}

data class PlexMarker(val type: String, val startMs: Long, val endMs: Long)

/** Kapitel eines Films (vom Server, mit Vorschaubild, falls erzeugt). */
data class PlexChapter(val index: Int, val title: String?, val startMs: Long, val endMs: Long, val thumb: String?)

/**
 * Zugriff auf die Mediatheken des Plex-Servers für die Oberfläche „Mediatheken“:
 * Reihen, Gitter, Kategorien, Detailseiten, Suche, gesehen/ungesehen.
 */
/** Datenquelle der Mediatheken-Oberfläche (Plex-Server; in Tests eine Attrappe). */
interface MediaSource {
    suspend fun sections(): List<PlexSection>?
    suspend fun continueWatching(): List<PlexMediaItem>?
    suspend fun recentlyAdded(section: PlexSection, count: Int): List<PlexMediaItem>?
    suspend fun inProgress(section: PlexSection): List<PlexMediaItem>?
    suspend fun recommendation(section: PlexSection): PlexMediaItem?
    suspend fun page(section: PlexSection, start: Int, size: Int, sort: String, unwatched: Boolean, genre: String?): Pair<List<PlexMediaItem>, Int>?
    suspend fun genres(section: PlexSection): List<PlexGenre>?
    suspend fun item(ratingKey: String): PlexMediaItem?
    suspend fun children(ratingKey: String): List<PlexMediaItem>?
    suspend fun onDeck(showKey: String): PlexMediaItem?
    suspend fun similar(ratingKey: String): List<PlexMediaItem>?
    suspend fun search(query: String): List<PlexHub>?
    suspend fun setWatched(ratingKey: String, watched: Boolean): Boolean
    suspend fun mediaInfo(ratingKey: String): PlexMediaInfo?
    /** Watchlist des Plex-Kontos: Titel auf dem eigenen Server und Zahl der Titel, die dort fehlen. */
    suspend fun watchlist(): Pair<List<PlexMediaItem>, Int>?
    suspend fun watchlistGuids(): Set<String>?
    suspend fun setWatchlist(item: PlexMediaItem, on: Boolean): Boolean
    // Konto
    suspend fun account(): PlexUser?
    suspend fun homeUsers(): List<PlexUser>?
    /** null = ok, sonst Fehlertext. */
    suspend fun switchUser(uuid: String, pin: String?): String?
    suspend fun servers(): List<PlexServerInfo>?
    suspend fun chooseServer(id: String?): Boolean
    /** Name des Servers, mit dem gerade gesprochen wird, und ob im Heimnetz. */
    fun serverLabel(): Pair<String?, Boolean>
}

/** Bilder für die Oberfläche. */
interface ImageSource {
    fun cached(path: String?, w: Int, h: Int): Bitmap?
    suspend fun load(path: String?, w: Int, h: Int): Bitmap?
}

class PlexLibrary(val engine: PlexEngine) : MediaSource {

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun <T> io(block: () -> T): T? = withContext(Dispatchers.IO) {
        runCatching { if (!engine.ensureServer()) null else block() }.getOrNull()
    }

    private fun container(path: String): JSONObject? = engine.get(path).optJSONObject("MediaContainer")

    override suspend fun sections(): List<PlexSection>? = io {
        val dirs = container("/library/sections")?.optJSONArray("Directory") ?: JSONArray()
        (0 until dirs.length()).mapNotNull { dirs.optJSONObject(it) }
            .filter { it.optString("type") == "movie" || it.optString("type") == "show" }
            .map { PlexSection(it.optString("key"), it.optString("title"), it.optString("type")) }
    }

    override suspend fun continueWatching(): List<PlexMediaItem>? = io {
        val hubs = container("/hubs/continueWatching")?.optJSONArray("Hub") ?: JSONArray()
        (0 until hubs.length()).flatMap { engine.metadata(hubs.optJSONObject(it)) }
    }

    /** Zuletzt hinzugefügt: bei Serien die Serien mit neuen Folgen (wie bei Plex), bei Filmen die Filme. */
    override suspend fun recentlyAdded(section: PlexSection, count: Int): List<PlexMediaItem>? = io {
        val items = if (section.isShows) {
            // Neueste Folgen holen und zu ihren Serien zusammenfassen
            val eps = engine.metadata(container("/library/sections/${section.key}/all?type=4&sort=addedAt:desc&X-Plex-Container-Start=0&X-Plex-Container-Size=${count * 4}"))
            val showKeys = LinkedHashSet<String>()
            eps.forEach { e -> e.grandparentRatingKey?.let { showKeys += it } }
            val keys = showKeys.take(count)
            if (keys.isEmpty()) emptyList() else
                engine.metadata(container("/library/metadata/${keys.joinToString(",")}")).sortedBy { keys.indexOf(it.ratingKey) }
        } else engine.metadata(container("/library/sections/${section.key}/all?type=1&sort=addedAt:desc&X-Plex-Container-Start=0&X-Plex-Container-Size=$count"))
        items
    }

    /** Angefangene Titel nur dieser Mediathek (Fortsetzen). */
    override suspend fun inProgress(section: PlexSection): List<PlexMediaItem>? = io {
        val hubs = container("/hubs/continueWatching")?.optJSONArray("Hub") ?: JSONArray()
        (0 until hubs.length()).flatMap { engine.metadata(hubs.optJSONObject(it)) }
            .filter { it.librarySectionId == null || it.librarySectionId == section.key }
    }

    /** Eine zufällige ungesehene Empfehlung aus der Mediathek. */
    override suspend fun recommendation(section: PlexSection): PlexMediaItem? = io {
        val base = "/library/sections/${section.key}/all?type=${section.itemType}&X-Plex-Container-Start=0&X-Plex-Container-Size=1"
        val r = runCatching { engine.metadata(container("$base&unwatched=1&sort=random")).firstOrNull() }.getOrNull()
            ?: runCatching { engine.metadata(container("$base&sort=random")).firstOrNull() }.getOrNull()
        r?.let { full(it.ratingKey ?: return@let it) ?: it }
    }

    /** Ein Stück der Mediathek für das Gitter. sort z. B. „titleSort“, „addedAt:desc“, „year:desc“. */
    override suspend fun page(section: PlexSection, start: Int, size: Int, sort: String, unwatched: Boolean, genre: String?): Pair<List<PlexMediaItem>, Int>? = io {
        val q = StringBuilder("/library/sections/${section.key}/all?type=${section.itemType}&sort=${enc(sort)}")
            .append("&X-Plex-Container-Start=$start&X-Plex-Container-Size=$size")
        if (unwatched) q.append("&unwatched=1")
        if (genre != null) q.append("&genre=${enc(genre)}")
        val c = container(q.toString())
        engine.metadata(c) to (c?.optInt("totalSize", -1)?.takeIf { it >= 0 } ?: c?.optInt("size") ?: 0)
    }

    override suspend fun genres(section: PlexSection): List<PlexGenre>? = io {
        val dirs = container("/library/sections/${section.key}/genre?type=${section.itemType}")?.optJSONArray("Directory") ?: JSONArray()
        (0 until dirs.length()).mapNotNull { dirs.optJSONObject(it) }.map { PlexGenre(it.optString("key"), it.optString("title")) }
    }

    /** Vollständige Daten eines Titels. */
    override suspend fun item(ratingKey: String): PlexMediaItem? = io { full(ratingKey) }

    private fun full(ratingKey: String): PlexMediaItem? =
        engine.metadata(container("/library/metadata/$ratingKey")).firstOrNull()

    override suspend fun children(ratingKey: String): List<PlexMediaItem>? = io { engine.metadata(container("/library/metadata/$ratingKey/children")) }

    /** Folge, mit der eine Serie weitergeht: angefangen bzw. nächste ungesehene, sonst S1 F1. */
    override suspend fun onDeck(showKey: String): PlexMediaItem? = io {
        val show = container("/library/metadata/$showKey?includeOnDeck=1")?.optJSONArray("Metadata")?.optJSONObject(0)
        show?.optJSONObject("OnDeck")?.let { engine.metadata(it).firstOrNull() }
    }

    override suspend fun similar(ratingKey: String): List<PlexMediaItem>? = io {
        engine.metadata(container("/library/metadata/$ratingKey/similar?X-Plex-Container-Start=0&X-Plex-Container-Size=20"))
    }

    override suspend fun search(query: String): List<PlexHub>? = io {
        val hubs = container("/hubs/search?query=${enc(query)}&limit=20&includeCollections=0")?.optJSONArray("Hub") ?: JSONArray()
        (0 until hubs.length()).mapNotNull { hubs.optJSONObject(it) }.mapNotNull { h ->
            val items = engine.metadata(h).filter { it.isMovie || it.isShow || it.isEpisode }
            if (items.isEmpty()) null else PlexHub(h.optString("type"), when (h.optString("type")) {
                "movie" -> tr("Filme"); "show" -> tr("Serien"); "episode" -> tr("Folgen"); else -> h.optString("title")
            }, items)
        }
    }

    override suspend fun setWatched(ratingKey: String, watched: Boolean): Boolean = io {
        engine.call("/:/${if (watched) "scrobble" else "unscrobble"}?key=$ratingKey&identifier=com.plexapp.plugins.library", "PUT") in 200..299
    } ?: false

    /** Technik der ersten Datei (Auflösung, HDR, Ton- und Untertitelspuren). */
    override suspend fun mediaInfo(ratingKey: String): PlexMediaInfo? = io {
        val m = container("/library/metadata/$ratingKey")?.optJSONArray("Metadata")?.optJSONObject(0) ?: return@io null
        parseMedia(m)
    }

    override suspend fun watchlist(): Pair<List<PlexMediaItem>, Int>? = io {
        val c = engine.discover("/library/sections/watchlist/all?X-Plex-Container-Start=0&X-Plex-Container-Size=300")?.optJSONObject("MediaContainer")
        val arr = c?.optJSONArray("Metadata") ?: JSONArray()
        val guids = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("guid")?.takeIf { g -> g.isNotBlank() } }
        val local = guids.mapNotNull { g -> runCatching { engine.metadata(container("/library/all?guid=${enc(g)}")).firstOrNull() }.getOrNull() }
        local to (guids.size - local.size)
    }

    override suspend fun watchlistGuids(): Set<String>? = io {
        val arr = engine.discover("/library/sections/watchlist/all?X-Plex-Container-Start=0&X-Plex-Container-Size=300")
            ?.optJSONObject("MediaContainer")?.optJSONArray("Metadata") ?: JSONArray()
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("guid")?.takeIf { g -> g.isNotBlank() } }.toSet()
    }

    override suspend fun setWatchlist(item: PlexMediaItem, on: Boolean): Boolean = io {
        val id = item.guid?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: return@io false
        engine.discover("/actions/${if (on) "addToWatchlist" else "removeFromWatchlist"}?ratingKey=$id", "PUT") != null
    } ?: false

    override suspend fun account() = engine.account()
    override suspend fun homeUsers() = engine.homeUsers()
    override suspend fun switchUser(uuid: String, pin: String?) = engine.switchUser(uuid, pin)
    override suspend fun servers() = engine.servers()
    override suspend fun chooseServer(id: String?) = engine.chooseServer(id)
    override fun serverLabel(): Pair<String?, Boolean> = engine.serverName to engine.serverIsLocal

    fun imageUrl(path: String, w: Int, h: Int) = engine.transcodeUrl(path, w, h)

    companion object {
        private fun JSONObject.s(k: String) = if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }
        private fun JSONObject.i(k: String) = if (has(k) && !isNull(k)) optInt(k) else null

        fun parseStreams(part: JSONObject?): List<PlexStream> {
            val arr = part?.optJSONArray("Stream") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { st ->
                PlexStream(
                    id = st.optLong("id"), type = st.optInt("streamType"), codec = st.s("codec"),
                    language = st.s("language"), languageCode = st.s("languageCode"), title = st.s("title"),
                    channels = st.i("channels"), selected = st.optBoolean("selected"), default = st.optBoolean("default"),
                    forced = st.optBoolean("forced"), external = st.has("key"), displayTitle = st.s("displayTitle"),
                    extendedDisplayTitle = st.s("extendedDisplayTitle"), bitDepth = st.i("bitDepth"), profile = st.s("profile"),
                    colorTrc = st.s("colorTrc"), dovi = st.optBoolean("DOVIPresent"), doviProfile = st.i("DOVIProfile"),
                    width = st.i("width"), height = st.i("height"),
                    frameRate = if (st.has("frameRate")) st.optDouble("frameRate").takeIf { !it.isNaN() } else null,
                )
            }
        }

        fun parseMedia(m: JSONObject): PlexMediaInfo? {
            val media = m.optJSONArray("Media")?.optJSONObject(0) ?: return null
            val part = media.optJSONArray("Part")?.optJSONObject(0)
            val streams = parseStreams(part)
            return PlexMediaInfo(
                container = media.s("container"), videoCodec = media.s("videoCodec"), videoResolution = media.s("videoResolution"),
                width = media.i("width"), height = media.i("height"),
                aspectRatio = if (media.has("aspectRatio")) media.optDouble("aspectRatio").takeIf { !it.isNaN() && it > 0 } else null,
                bitrate = media.i("bitrate"), size = part?.optLong("size")?.takeIf { it > 0 },
                videoStream = streams.firstOrNull { it.type == 1 },
                audio = streams.filter { it.type == 2 }, subtitles = streams.filter { it.type == 3 },
            )
        }

        fun parseChapters(m: JSONObject): List<PlexChapter> {
            val arr = m.optJSONArray("Chapter") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map {
                PlexChapter(it.optInt("index"), it.s("tag"), it.optLong("startTimeOffset"), it.optLong("endTimeOffset"), it.s("thumb"))
            }.sortedBy { it.startMs }
        }

        fun parseMarkers(m: JSONObject): List<PlexMarker> {
            val arr = m.optJSONArray("Marker") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map {
                PlexMarker(it.optString("type"), it.optLong("startTimeOffset"), it.optLong("endTimeOffset"))
            }
        }
    }
}

/**
 * Bilder für die Mediatheken: Arbeitsspeicher (LRU) + Zwischenspeicher auf der Box (wird bei Platzbedarf von
 * Android geleert). Höchstens 4 Downloads gleichzeitig, RGB_565 halbiert den Speicherbedarf.
 */
class PlexImages(context: Context, private val library: PlexLibrary) : ImageSource {
    private val dir = File(context.cacheDir, "media_images").apply { mkdirs() }
    private val gate = Semaphore(4)
    private val memory: LruCache<String, Bitmap>

    init {
        val classMb = (context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).memoryClass
        val bytes = (classMb * 1024 * 1024 / 6).coerceIn(8 * 1024 * 1024, 40 * 1024 * 1024)
        memory = object : LruCache<String, Bitmap>(bytes) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
        trimDisk()
    }

    private fun name(path: String, w: Int, h: Int) = "m_${(path + "@" + w + "x" + h).hashCode().toUInt()}.jpg"

    override fun cached(path: String?, w: Int, h: Int): Bitmap? = path?.let { memory.get(name(it, w, h)) }

    override suspend fun load(path: String?, w: Int, h: Int): Bitmap? {
        path ?: return null
        val n = name(path, w, h)
        memory.get(n)?.let { return it }
        return gate.withPermit {
            memory.get(n) ?: withContext(Dispatchers.IO) {
                val f = File(dir, n)
                if (!f.exists()) runCatching {
                    val c = URL(library.imageUrl(path, w, h)).openConnection() as HttpURLConnection
                    c.connectTimeout = 10_000; c.readTimeout = 15_000
                    try {
                        if (c.responseCode == 200) {
                            val tmp = File(dir, "$n.part")
                            c.inputStream.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
                            tmp.renameTo(f)
                        }
                    } finally { c.disconnect() }
                }
                if (!f.exists()) null
                else runCatching { BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }) }.getOrNull()
            }?.also { memory.put(n, it) }
        }
    }

    fun clear() = memory.evictAll()

    /** Zwischenspeicher auf höchstens 150 MB halten (älteste zuerst löschen). */
    private fun trimDisk() = runCatching {
        val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return@runCatching
        var total = files.sumOf { it.length() }
        for (f in files) { if (total < 150L * 1024 * 1024) break; total -= f.length(); f.delete() }
    }
}
